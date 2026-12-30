// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.core.apis.http.request;

import dan200.computercraft.api.lua.*;
import dan200.computercraft.core.apis.HTTPAPI;
import dan200.computercraft.core.apis.handles.ReadHandle;
import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.Optional;

/// An http response for streaming requests.
///
/// This provides the same methods as a [HttpResponseHandle] (and thus a [`file`][ReadHandle]), but with additional
/// support for asynchronous reading of the body.
///
/// @cc.usage Make a streaming HTTP request and then print the response line-by-line.
///
/// ```lua
/// local response = assert(http.get { url = "https://example.tweaked.cc/stream", streaming = true })
/// while true do
///   local line = response.readLine()
///   if not line then break end
///   print(line)
/// end
/// response.close()
/// ```
/// @cc.module http.StreamingResponse
/// @cc.since 1.121.0
/// @see HTTPAPI#request(IArguments)
public final class HttpStreamReader {
    private final HttpBodyStream stream;
    private final String address;

    private boolean isClosed = false;

    public HttpStreamReader(HttpBodyStream stream, String address) {
        this.stream = stream;
        this.address = address;
    }

    private void checkOpen() throws LuaException {
        if (isClosed) {
            throw new LuaException("attempt to use a closed connection");
        }
    }

    /// Close this HTTP response, terminating the connection to the server.
    ///
    /// Once a response has closed it may no longer be read from.
    ///
    /// @throws LuaException If the response has already been closed.
    @LuaFunction
    public void close() throws LuaException {
        checkOpen();
        isClosed = true;
        stream.closeStream();
    }

    private abstract class ContentPoller implements ILuaCallback {
        private final MethodResult pull = MethodResult.pullEvent(HttpRequest.CONTENT_EVENT, this);

        @Override
        public MethodResult resume(@Nullable Object[] args) throws LuaException {
            if (args.length < 2 || !Objects.equals(args[0], HttpRequest.CONTENT_EVENT) || !Objects.equals(args[1], address)) {
                return pull;
            }

            checkOpen();
            return pollBody();
        }

        MethodResult awaitContent() {
            stream.markWaiting();
            return pull;
        }

        abstract MethodResult pollBody() throws LuaException;
    }

    private int getCount(Optional<Integer> countArg) throws LuaException {
        int count = countArg.orElse(1);
        if (count < 0) throw new LuaException("Cannot read a negative number of bytes");
        if (count > stream.getMaxReadable()) {
            throw new LuaException("Cannot read more than " + stream.getMaxReadable() + " bytes");
        }
        return count;
    }

    /// Read a number of bytes from the response's body.
    ///
    /// If the body does not contain sufficient bytes, and the request is still open, this function will block, waiting
    /// until the body contains sufficient bytes. [#take(java.util.Optional)] if you do not want to block.
    ///
    /// This function can be called with 0 to determine whether the stream is finished. `read(0)` will return the empty
    /// string *immediately* if there is readable data or the request is still open, and `nil` if there is no data and
    /// the request is closed.
    ///
    /// @param countArg The number of bytes to read. When absent, a single byte will be read.
    /// @return The read bytes.
    /// @throws LuaException When trying to read a negative number of bytes.
    /// @throws LuaException When trying to read too many bytes.
    /// @throws LuaException If the response has been closed.
    /// @cc.treturn [1] nil If we are at the end of the response's body.
    /// @cc.treturn [2] string The bytes read as a string.
    @LuaFunction
    public MethodResult read(Optional<Integer> countArg) throws LuaException {
        checkOpen();
        var count = getCount(countArg);

        // Fast path for non-blocking reads or if the stream has sufficient contents/is finished.
        var finished = stream.isFinished();
        var readable = stream.getReadable();
        if (finished && readable == 0) return MethodResult.of();
        if (count == 0) return MethodResult.of("");
        if (finished || readable >= count) {
            return MethodResult.of(stream.read(Math.min(readable, count)).asReadOnlyBuffer());
        }

        return new ReadPoller(count).pollBody();
    }

    private final class ReadPoller extends ContentPoller {
        private final int count;

        private ReadPoller(int count) {
            this.count = count;
        }

        @Override
        MethodResult pollBody() {
            var finished = stream.isFinished();
            var readable = stream.getReadable();
            if (finished && readable == 0) return MethodResult.of();
            if (finished || readable >= count) {
                return MethodResult.of(stream.read(Math.min(readable, count)).asReadOnlyBuffer());
            }

            return awaitContent();
        }
    }

    /// Read at most `count` bytes from the response's body.
    ///
    /// This function behaves as a non-blocking version of [#read(java.util.Optional)]. If the response's body
    /// contains fewer than `count` bytes, this function returns immediately, rather than waiting for new content to
    /// become available. The [`http_content`] event can be used to wait for new data to be added to the response's
    /// body.
    ///
    /// This function can be called with 0 to determine whether the stream is finished. `take(0)` will return the empty
    /// string if there is readable data or the request is still open, and `nil` if there is no data and the request is
    /// closed.
    ///
    /// @param countArg The number of bytes to read. When absent, a single byte will be read.
    /// @return The read bytes.
    /// @throws LuaException When trying to read a negative number of bytes.
    /// @throws LuaException When trying to read too many bytes.
    /// @throws LuaException If the response has been closed.
    /// @cc.see http_content
    /// @cc.treturn [1] nil If we are at the end of the response's body.
    /// @cc.treturn [2] string The bytes read as a string.
    /// @see #read(Optional)
    @LuaFunction
    public Object @Nullable [] take(Optional<Integer> countArg) throws LuaException {
        checkOpen();
        var count = getCount(countArg);

        var readable = stream.getReadable();
        if (stream.isFinished() && readable == 0) return null;
        if (count == 0) return new Object[]{ "" };
        return new Object[]{ stream.read(Math.min(readable, count)).asReadOnlyBuffer() };
    }

    /// Read the remainder of the response's body.
    ///
    /// @return The remaining contents of the body.
    /// @throws LuaException If the response has been closed.
    /// @throws LuaException If the body is too large to be read in one go.
    /// @cc.treturn string The remaining response body.
    @LuaFunction
    public MethodResult readAll() throws LuaException {
        checkOpen();
        return new ReadAllPoller().pollBody();
    }

    private final class ReadAllPoller extends ContentPoller {
        @Override
        MethodResult pollBody() throws LuaException {
            var readable = stream.getReadable();
            if (readable > stream.getMaxReadable()) throw new LuaException("Body is too large to read at once");
            if (stream.isFinished()) return MethodResult.of(stream.read(readable).asReadOnlyBuffer());
            return awaitContent();
        }
    }

    /// Read a line from the response's body.
    ///
    /// @param withTrailingArg Whether to include the newline characters with the returned string. Defaults to `false`.
    /// @return The read string.
    /// @throws LuaException If the response has been closed.
    /// @throws LuaException If the line is too large to be read in one go.
    /// @cc.treturn string|nil The read line or `nil` if at the end of the response.
    @LuaFunction
    public MethodResult readLine(Optional<Boolean> withTrailingArg) throws LuaException {
        checkOpen();

        boolean withTrailing = withTrailingArg.orElse(false);
        return new ReadLinePoller(withTrailing).pollBody();
    }

    private final class ReadLinePoller extends ContentPoller {
        private static final byte LF = '\n';
        private static final byte CR = '\r';

        private final boolean withTrailing;

        private ReadLinePoller(boolean withTrailing) {
            this.withTrailing = withTrailing;
        }

        @Override
        MethodResult pollBody() throws LuaException {
            // If at the end of the stream, then return nil.
            var readable = stream.getReadable();
            if (stream.isFinished() && readable == 0) return MethodResult.of();

            var result = stream.readUntil(LF);
            if (result != null) {
                if (!withTrailing) trimLineFeed(result);
                return MethodResult.of(result.asReadOnlyBuffer());
            }

            // If the response is larger than the buffer size, then it's impossible for us to ever read a line.
            if (readable > stream.getMaxReadable()) throw new LuaException("Line is too large to read at once");

            return awaitContent();
        }

        private static void trimLineFeed(ByteBuffer buffer) {
            if (buffer.hasRemaining() && buffer.get(buffer.limit() - 1) == LF) {
                buffer.limit(buffer.limit() - 1);
                if (buffer.hasRemaining() && buffer.get(buffer.limit() - 1) == CR) {
                    buffer.limit(buffer.limit() - 1);
                }
            }
        }
    }
}
