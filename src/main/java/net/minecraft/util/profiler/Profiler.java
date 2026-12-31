package net.minecraft.util.profiler;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Profiler {
    private static final Logger LOGGER = LogManager.getLogger();
    private final List<String> locations = Lists.newArrayList();
    private final List<Long> times = Lists.newArrayList();
    public boolean profiling;
    private String currentLocation = "";
    private final Map<String, Long> timesByLocation = Maps.newHashMap();

    public void reset() {
        this.timesByLocation.clear();
        this.currentLocation = "";
        this.locations.clear();
    }

    public void push(String location) {
        if (this.profiling) {
            if (this.currentLocation.length() > 0) {
                this.currentLocation = this.currentLocation + ".";
            }

            this.currentLocation = this.currentLocation + location;
            this.locations.add(this.currentLocation);
            this.times.add(System.nanoTime());
        }
    }

    public void pop() {
        if (this.profiling) {
            long l = System.nanoTime();
            long m = this.times.remove(this.times.size() - 1);
            this.locations.remove(this.locations.size() - 1);
            long n = l - m;
            if (this.timesByLocation.containsKey(this.currentLocation)) {
                this.timesByLocation.put(this.currentLocation, this.timesByLocation.get(this.currentLocation) + n);
            } else {
                this.timesByLocation.put(this.currentLocation, n);
            }

            if (n > 100000000L) {
                LOGGER.warn("Something's taking too long! '" + this.currentLocation + "' took aprox " + n / 1000000.0 + " ms");
            }

            this.currentLocation = !this.locations.isEmpty() ? this.locations.get(this.locations.size() - 1) : "";
        }
    }

    public List<Profiler.Result> getResults(String location) {
        if (!this.profiling) {
            return null;
        }

        String string = location;
        long l = this.timesByLocation.containsKey("root") ? this.timesByLocation.get("root") : 0L;
        long m = this.timesByLocation.containsKey(location) ? this.timesByLocation.get(location) : -1L;
        List<Profiler.Result> list = Lists.newArrayList();
        if (location.length() > 0) {
            location = location + ".";
        }

        long n = 0L;

        for (String string2 : this.timesByLocation.keySet()) {
            if (string2.length() > location.length() && string2.startsWith(location) && string2.indexOf(".", location.length() + 1) < 0) {
                n += this.timesByLocation.get(string2);
            }
        }

        float f = (float)n;
        if (n < m) {
            n = m;
        }

        if (l < n) {
            l = n;
        }

        for (String string3 : this.timesByLocation.keySet()) {
            if (string3.length() > location.length() && string3.startsWith(location) && string3.indexOf(".", location.length() + 1) < 0) {
                long o = this.timesByLocation.get(string3);
                double d = o * 100.0 / n;
                double e = o * 100.0 / l;
                String string4 = string3.substring(location.length());
                list.add(new Profiler.Result(string4, d, e));
            }
        }

        for (String string5 : this.timesByLocation.keySet()) {
            this.timesByLocation.put(string5, this.timesByLocation.get(string5) * 999L / 1000L);
        }

        if ((float)n > f) {
            list.add(new Profiler.Result("unspecified", ((float)n - f) * 100.0 / n, ((float)n - f) * 100.0 / l));
        }

        Collections.sort(list);
        list.add(0, new Profiler.Result(string, 100.0, n * 100.0 / l));
        return list;
    }

    public void swap(String location) {
        this.pop();
        this.push(location);
    }

    public String getCurrentLocation() {
        return this.locations.size() == 0 ? "[UNKNOWN]" : this.locations.get(this.locations.size() - 1);
    }

    public static final class Result implements Comparable<Profiler.Result> {
        public double percentageOfParent;
        public double percentageOfTotal;
        public String location;

        public Result(String location, double percentageOfParent, double percentageOfTotal) {
            this.location = location;
            this.percentageOfParent = percentageOfParent;
            this.percentageOfTotal = percentageOfTotal;
        }

        public int compareTo(Profiler.Result result) {
            if (result.percentageOfParent < this.percentageOfParent) {
                return -1;
            } else {
                return result.percentageOfParent > this.percentageOfParent ? 1 : result.location.compareTo(this.location);
            }
        }

        public int getColor() {
            return (this.location.hashCode() & 11184810) + 4473924;
        }
    }
}
