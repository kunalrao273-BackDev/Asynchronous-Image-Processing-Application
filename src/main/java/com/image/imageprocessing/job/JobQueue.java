package com.image.imageprocessing.job;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class JobQueue {
    public static BlockingQueue<Job> queue = new LinkedBlockingQueue<>();
}