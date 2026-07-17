package com.example.demo.batch;

import java.nio.file.Files;
import java.util.*;
import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.core.io.ClassPathResource;

/**
 * Splits the CSV file into multiple line-ranges.
 * Each thread reads only its assigned portion.
 */
public class CustomerPartitioner implements Partitioner {

    @Override
    public Map<String, ExecutionContext> partition(int gridSize) {
        Map<String, ExecutionContext> map = new HashMap<>();

        try {
            // Count total lines
            int total = Files.readAllLines(new ClassPathResource("customers.csv").getFile().toPath()).size();
            total -= 1; // remove header

            int range = total / gridSize;
            int start = 1;
            int end = range;

            for (int i = 0; i < gridSize; i++) {

                ExecutionContext ctx = new ExecutionContext();
                ctx.putInt("start", start);
                ctx.putInt("end", end);
                ctx.putString("file", "customers.csv");

                map.put("partition-" + i, ctx);

                start = end + 1;
                end += range;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return map;
    }
}
