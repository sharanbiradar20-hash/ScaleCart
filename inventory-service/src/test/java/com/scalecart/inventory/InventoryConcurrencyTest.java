package com.scalecart.inventory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import com.scalecart.inventory.service.InventoryService;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class InventoryConcurrencyTest {
    @Autowired InventoryService inventory;
    @Test void concurrentReservationsNeverOversellAndReleaseIsIdempotent() throws Exception {
        inventory.setStock(42L, 5);
        int buyers = 10;
        ExecutorService pool = Executors.newFixedThreadPool(buyers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>>fs = new ArrayList<>();
        for (int i = 0;i<buyers;i++) {
            long orderId = 1000L + i;
            fs.add(pool.submit(() -> {start.await();return inventory.reserve(orderId, 42L, 1);}));
        }
        start.countDown();
        long ok = 0;
        for (var f : fs) if (f.get(60, TimeUnit.SECONDS)) ok++;
        pool.shutdown();
        assertEquals(5, ok);
        assertEquals(0, inventory.getStock(42L));
        // duplicate reserve for a winning order must not decrement again; duplicate release must not increment twice
        long winner = -1;
        for (int i = 0;i<buyers;i++) if (inventory.reserve(1000L + i, 42L, 1)) {
            winner = 1000L + i;
            break;
        }
        assertTrue(winner> 0);
        assertEquals(0, inventory.getStock(42L));
        inventory.release(winner, 42L);
        inventory.release(winner, 42L);
        assertEquals(1, inventory.getStock(42L));
    }
}
