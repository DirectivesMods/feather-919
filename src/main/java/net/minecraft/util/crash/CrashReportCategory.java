package net.minecraft.util.crash;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.state.BlockState;
import net.minecraft.util.math.BlockPos;

public class CrashReportCategory {
    private final CrashReport report;
    private final String title;
    private final List<CrashReportCategory.Entry> entries = Lists.newArrayList();
    private StackTraceElement[] stackTrace = new StackTraceElement[0];

    public CrashReportCategory(CrashReport report, String title) {
        this.report = report;
        this.title = title;
    }

    public static String formatPosition(double x, double y, double z) {
        return String.format("%.2f,%.2f,%.2f - %s", x, y, z, formatPosition(new BlockPos(x, y, z)));
    }

    public static String formatPosition(BlockPos pos) {
        int i = pos.getX();
        int j = pos.getY();
        int k = pos.getZ();
        StringBuilder stringBuilder = new StringBuilder();

        try {
            stringBuilder.append(String.format("World: (%d,%d,%d)", i, j, k));
        } catch (Throwable throwable) {
            stringBuilder.append("(Error finding world loc)");
        }

        stringBuilder.append(", ");

        try {
            int l = i >> 4;
            int m = k >> 4;
            int n = i & 15;
            int o = j >> 4;
            int p = k & 15;
            int q = l << 4;
            int r = m << 4;
            int s = (l + 1 << 4) - 1;
            int t = (m + 1 << 4) - 1;
            stringBuilder.append(String.format("Chunk: (at %d,%d,%d in %d,%d; contains blocks %d,0,%d to %d,255,%d)", n, o, p, l, m, q, r, s, t));
        } catch (Throwable throwable2) {
            stringBuilder.append("(Error finding chunk loc)");
        }

        stringBuilder.append(", ");

        try {
            int u = i >> 9;
            int v = k >> 9;
            int w = u << 5;
            int x = v << 5;
            int y = (u + 1 << 5) - 1;
            int z = (v + 1 << 5) - 1;
            int aa = u << 9;
            int ab = v << 9;
            int ac = (u + 1 << 9) - 1;
            int ad = (v + 1 << 9) - 1;
            stringBuilder.append(
                String.format("Region: (%d,%d; contains chunks %d,%d to %d,%d, blocks %d,0,%d to %d,255,%d)", u, v, w, x, y, z, aa, ab, ac, ad)
            );
        } catch (Throwable throwable3) {
            stringBuilder.append("(Error finding world loc)");
        }

        return stringBuilder.toString();
    }

    public void add(String key, Callable<String> value) {
        try {
            this.add(key, value.call());
        } catch (Throwable throwable) {
            this.add(key, throwable);
        }
    }

    public void add(String key, Object value) {
        this.entries.add(new CrashReportCategory.Entry(key, value));
    }

    public void add(String key, Throwable value) {
        this.add(key, (Object)value);
    }

    public int getStackTrace(int ignoredCallCount) {
        StackTraceElement[] stackTraceElements = Thread.currentThread().getStackTrace();
        if (stackTraceElements.length <= 0) {
            return 0;
        }

        this.stackTrace = new StackTraceElement[stackTraceElements.length - 3 - ignoredCallCount];
        System.arraycopy(stackTraceElements, 3 + ignoredCallCount, this.stackTrace, 0, this.stackTrace.length);
        return this.stackTrace.length;
    }

    public boolean validateStackTrace(StackTraceElement lastIncludedElement, StackTraceElement firstIgnoredElement) {
        if (this.stackTrace.length != 0 && lastIncludedElement != null) {
            StackTraceElement stackTraceElement = this.stackTrace[0];
            if (stackTraceElement.isNativeMethod() == lastIncludedElement.isNativeMethod()
                && stackTraceElement.getClassName().equals(lastIncludedElement.getClassName())
                && stackTraceElement.getFileName().equals(lastIncludedElement.getFileName())
                && stackTraceElement.getMethodName().equals(lastIncludedElement.getMethodName())) {
                if (firstIgnoredElement != null != this.stackTrace.length > 1) {
                    return false;
                }

                if (firstIgnoredElement != null && !this.stackTrace[1].equals(firstIgnoredElement)) {
                    return false;
                }

                this.stackTrace[0] = lastIncludedElement;
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public void trimStackTrace(int amount) {
        StackTraceElement[] stackTraceElements = new StackTraceElement[this.stackTrace.length - amount];
        System.arraycopy(this.stackTrace, 0, stackTraceElements, 0, stackTraceElements.length);
        this.stackTrace = stackTraceElements;
    }

    public void addDetails(StringBuilder sb) {
        sb.append("-- ").append(this.title).append(" --\n");
        sb.append("Details:");

        for (CrashReportCategory.Entry entry : this.entries) {
            sb.append("\n\t");
            sb.append(entry.getKey());
            sb.append(": ");
            sb.append(entry.getValue());
        }

        if (this.stackTrace != null && this.stackTrace.length > 0) {
            sb.append("\nStacktrace:");

            for (StackTraceElement stackTraceElement : this.stackTrace) {
                sb.append("\n\tat ");
                sb.append(stackTraceElement.toString());
            }
        }
    }

    public StackTraceElement[] getStackTrace() {
        return this.stackTrace;
    }

    public static void addBlockDetails(CrashReportCategory category, BlockPos pos, Block block, int metadata) {
        final int i = Block.getId(block);
        category.add("Block type", new Callable<String>() {
            public String call() throws Exception {
                try {
                    return String.format("ID #%d (%s // %s)", i, block.getTranslationKey(), block.getClass().getCanonicalName());
                } catch (Throwable throwable) {
                    return "ID #" + i;
                }
            }
        });
        category.add("Block data value", new Callable<String>() {
            public String call() throws Exception {
                if (metadata < 0) {
                    return "Unknown? (Got " + metadata + ")";
                }

                String string = String.format("%4s", Integer.toBinaryString(metadata)).replace(" ", "0");
                return String.format("%1$d / 0x%1$X / 0b%2$s", metadata, string);
            }
        });
        category.add("Block location", new Callable<String>() {
            public String call() throws Exception {
                return CrashReportCategory.formatPosition(pos);
            }
        });
    }

    public static void addBlockDetails(CrashReportCategory category, BlockPos pos, BlockState state) {
        category.add("Block", new Callable<String>() {
            public String call() throws Exception {
                return state.toString();
            }
        });
        category.add("Block location", new Callable<String>() {
            public String call() throws Exception {
                return CrashReportCategory.formatPosition(pos);
            }
        });
    }

    static class Entry {
        private final String key;
        private final String value;

        public Entry(String key, Object value) {
            this.key = key;
            if (value == null) {
                this.value = "~~NULL~~";
            } else if (value instanceof Throwable) {
                Throwable throwable = (Throwable)value;
                this.value = "~~ERROR~~ " + throwable.getClass().getSimpleName() + ": " + throwable.getMessage();
            } else {
                this.value = value.toString();
            }
        }

        public String getKey() {
            return this.key;
        }

        public String getValue() {
            return this.value;
        }
    }
}
