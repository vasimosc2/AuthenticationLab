package server;

import java.util.ArrayList;
public class Printer {
    private final String name;
    private ArrayList<String> jobQueue;

    public Printer(String name, ArrayList<String> filenames) {
        this.name = name;
        jobQueue = filenames;
    }

    public void print(String filename) {
        jobQueue.add(filename);
    }

    public ArrayList<String> queue() {
        return jobQueue;
    }

    public boolean topQueue(int job) {
        if(job >= jobQueue.size()){
            return false;
        }
        String filename = jobQueue.remove(job);
        jobQueue.add(0,  filename);
        return true;
    }

    public void clearQueue() {
        jobQueue = new ArrayList<String>();
    }

    public String status() {
        return "Printer " + name + " status:\n" + (jobQueue.size() > 0 ? "Printing..." : "Idle");
    }
}
