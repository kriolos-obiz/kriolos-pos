//    KriolOS POS
//    Copyright (c) 2019-2026 KriolOS
//
//    This program is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    This program is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with this program.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.format;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Concurrency stress tests verifying thread-safe NumberFormat access in {@link Formats}.
 */
class FormatsConcurrencyTest {

    @Test
    @DisplayName("Should format and parse INT, DOUBLE, CURRENCY, and PERCENT concurrently without state corruption")
    void shouldFormatAndParseConcurrently() throws Exception {
        int threads = 8;
        int iterationsPerThread = 500;
        var startGate = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(threads);

        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final int threadId = t;
                futures.add(executor.submit(() -> {
                    startGate.await();
                    for (int i = 0; i < iterationsPerThread; i++) {
                        int intVal = threadId * 1000 + i;
                        String intStr = Formats.INT.formatValue(intVal);
                        assertEquals(intVal, Formats.INT.parseValue(intStr));

                        double dblVal = (threadId + 1) * 12.5 + (i % 100) * 0.25;
                        String dblStr = Formats.DOUBLE.formatValue(dblVal);
                        assertEquals(dblVal, Formats.DOUBLE.parseValue(dblStr), 0.0001);

                        String curStr = Formats.CURRENCY.formatValue(dblVal);
                        assertEquals(dblVal, Formats.CURRENCY.parseValue(curStr), 0.01);

                        double pctVal = ((i % 90) + 10) / 100.0;
                        String pctStr = Formats.PERCENT.formatValue(pctVal);
                        assertEquals(pctVal, Formats.PERCENT.parseValue(pctStr), 0.001);
                    }
                    return null;
                }));
            }

            startGate.countDown();
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
