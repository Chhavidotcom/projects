package com.example.tinyurl;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("counters")
public class Counter {
    @Id
    private String id;

    private long sequence;

    protected Counter() {
    }

    public Counter(String id, long sequence) {
        this.id = id;
        this.sequence = sequence;
    }

    public long getSequence() {
        return sequence;
    }
}