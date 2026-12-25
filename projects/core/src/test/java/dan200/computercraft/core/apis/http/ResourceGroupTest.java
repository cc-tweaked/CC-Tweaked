// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.core.apis.http;

import dan200.computercraft.test.core.ReplaceUnderscoresDisplayNameGenerator;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayNameGeneration(ReplaceUnderscoresDisplayNameGenerator.class)
public class ResourceGroupTest {
    private static final int MAX = 16;
    private static final int PENDING = 8;

    @Test
    public void Queue_fails_when_full() {
        var counters = new Counters();
        var group = new ResourceGroup<MockResource>(() -> MAX);
        group.startup();

        for (var i = 0; i < MAX; i++) {
            assertTrue(new MockResource(group, counters).queue(), "Queued resource " + i);
            assertEquals(i + 1, counters.started().get(), "Started resource " + i);
        }

        assertFalse(new MockResource(group, counters).queue(), "Resource was not queued");
        assertEquals(MAX, counters.started().get(), "Resource was not started");
    }

    @Test
    public void Queue_fails_when_pending_full() {
        var counters = new Counters();
        var group = new ResourceGroup<MockResource>(() -> MAX, PENDING);
        group.startup();

        // Fill the main queue
        for (var i = 0; i < MAX; i++) {
            assertTrue(new MockResource(group, counters).queue(), "Queued resource " + i);
            assertEquals(i + 1, counters.started().get(), "Started resource " + i);
        }

        // Fill the pending queue: these should not start
        for (var i = 0; i < PENDING; i++) {
            assertTrue(new MockResource(group, counters).queue(), "Queued resource " + (MAX + i));
            assertEquals(MAX, counters.started().get(), "Did not start resource " + (MAX + i));
        }

        // And assert we fail once the pending queue is full.
        assertFalse(new MockResource(group, counters).queue(), "Resource was not queued");
        assertEquals(MAX, counters.started().get(), "Resource was not started");
    }

    @Test
    public void Start_pending_when_finished() {
        var counters = new Counters();
        var group = new ResourceGroup<MockResource>(() -> MAX, PENDING);
        group.startup();

        // Fill the main queue
        var firstTask = new MockResource(group, counters);
        assertTrue(firstTask.queue(), "Queued resource 0");
        for (var i = 1; i < MAX; i++) {
            assertTrue(new MockResource(group, counters).queue(), "Queued resource " + i);
            assertEquals(i + 1, counters.started().get(), "Started resource " + i);
        }

        // Create a pending task
        var pendingTask = new MockResource(group, counters);
        assertTrue(pendingTask.queue(), "Queued pending resource");
        assertEquals(MAX, counters.started().get(), "Did not start pending resource");

        // Finish the task, and assert our pending task was started.
        firstTask.finish();
        assertEquals(1, counters.finished().get(), "Task was finished");
        assertEquals(MAX + 1, counters.started().get());
    }

    private record Counters(AtomicInteger started, AtomicInteger finished) {
        private Counters() {
            this(new AtomicInteger(), new AtomicInteger());
        }
    }

    private static final class MockResource extends Resource<MockResource, Resource.ResourceState> {
        MockResource(ResourceGroup<MockResource> limiter, Counters counters) {
            super(limiter, new Pending(counters));
        }

        private void finish() {
            close(Started.class, () -> {
            });
        }

        @Override
        protected void start() {
            transformState(Pending.class, s -> {
                s.counters().started().incrementAndGet();
                return new Started(s.counters());
            });
        }

        private record Pending(Counters counters) implements ResourceState {
            @Override
            public void close() {
                counters.finished().incrementAndGet();
            }
        }

        private record Started(Counters counters) implements ResourceState {
            @Override
            public void close() {
                counters.finished().incrementAndGet();
            }
        }
    }
}
