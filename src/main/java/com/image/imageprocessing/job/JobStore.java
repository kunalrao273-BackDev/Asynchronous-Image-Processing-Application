package com.image.imageprocessing.job;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public class JobStore {
    public static Map<String, Job> jobs = new ConcurrentHashMap<>();
}