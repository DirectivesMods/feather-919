package net.minecraft.nbt;

import com.google.common.collect.Maps;
import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.Callable;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;
import net.ornithemc.feather.constants.NbtTypes;

public class NbtCompound extends NbtElement {
    private Map<String, NbtElement> elements = Maps.newHashMap();

    @Override
    void write(DataOutput output) throws IOException {
        for (String string : this.elements.keySet()) {
            NbtElement nbtElement = this.elements.get(string);
            writeElement(string, nbtElement, output);
        }

        output.writeByte(0);
    }

    @Override
    void read(DataInput input, int depth, NbtReadLimiter limiter) throws IOException {
        limiter.read(384L);
        if (depth > 512) {
            throw new RuntimeException("Tried to read NBT tag with too high complexity, depth > 512");
        }

        this.elements.clear();

        byte b;
        while ((b = readByte(input, limiter)) != 0) {
            String string = readString(input, limiter);
            limiter.read(224 + 16 * string.length());
            NbtElement nbtElement = createElement(b, string, input, depth + 1, limiter);
            if (this.elements.put(string, nbtElement) != null) {
                limiter.read(288L);
            }
        }
    }

    public Set<String> getKeys() {
        return this.elements.keySet();
    }

    @Override
    public byte getType() {
        return NbtTypes.COMPOUND;
    }

    public void put(String key, NbtElement element) {
        this.elements.put(key, element);
    }

    public void putByte(String key, byte value) {
        this.elements.put(key, new NbtByte(value));
    }

    public void putShort(String key, short value) {
        this.elements.put(key, new NbtShort(value));
    }

    public void putInt(String key, int value) {
        this.elements.put(key, new NbtInt(value));
    }

    public void putLong(String key, long value) {
        this.elements.put(key, new NbtLong(value));
    }

    public void putFloat(String key, float value) {
        this.elements.put(key, new NbtFloat(value));
    }

    public void putDouble(String key, double value) {
        this.elements.put(key, new NbtDouble(value));
    }

    public void putString(String key, String value) {
        this.elements.put(key, new NbtString(value));
    }

    public void putByteArray(String key, byte[] value) {
        this.elements.put(key, new NbtByteArray(value));
    }

    public void putIntArray(String key, int[] value) {
        this.elements.put(key, new NbtIntArray(value));
    }

    public void putBoolean(String key, boolean value) {
        this.putByte(key, (byte)(value ? 1 : 0));
    }

    public NbtElement get(String key) {
        return this.elements.get(key);
    }

    public byte getType(String key) {
        NbtElement nbtElement = this.elements.get(key);
        return nbtElement != null ? nbtElement.getType() : NbtTypes.END;
    }

    public boolean contains(String key) {
        return this.elements.containsKey(key);
    }

    public boolean contains(String key, int type) {
        int i = this.getType(key);
        if (i == type) {
            return true;
        }

        if (type != 99) {
            if (i > 0) {
            }

            return false;
        } else {
            return i == NbtTypes.BYTE || i == NbtTypes.SHORT || i == NbtTypes.INT || i == NbtTypes.LONG || i == NbtTypes.FLOAT || i == NbtTypes.DOUBLE;
        }
    }

    public byte getByte(String key) {
        try {
            return !this.contains(key, 99) ? 0 : ((NbtElement.Number)this.elements.get(key)).getByte();
        } catch (ClassCastException classCastException) {
            return 0;
        }
    }

    public short getShort(String key) {
        try {
            return !this.contains(key, 99) ? 0 : ((NbtElement.Number)this.elements.get(key)).getShort();
        } catch (ClassCastException classCastException) {
            return 0;
        }
    }

    public int getInt(String key) {
        try {
            return !this.contains(key, 99) ? 0 : ((NbtElement.Number)this.elements.get(key)).getInt();
        } catch (ClassCastException classCastException) {
            return 0;
        }
    }

    public long getLong(String key) {
        try {
            return !this.contains(key, 99) ? 0L : ((NbtElement.Number)this.elements.get(key)).getLong();
        } catch (ClassCastException classCastException) {
            return 0L;
        }
    }

    public float getFloat(String key) {
        try {
            return !this.contains(key, 99) ? 0.0F : ((NbtElement.Number)this.elements.get(key)).getFloat();
        } catch (ClassCastException classCastException) {
            return 0.0F;
        }
    }

    public double getDouble(String key) {
        try {
            return !this.contains(key, 99) ? 0.0 : ((NbtElement.Number)this.elements.get(key)).getDouble();
        } catch (ClassCastException classCastException) {
            return 0.0;
        }
    }

    public String getString(String key) {
        try {
            return !this.contains(key, NbtTypes.STRING) ? "" : this.elements.get(key).asString();
        } catch (ClassCastException classCastException) {
            return "";
        }
    }

    public byte[] getByteArray(String key) {
        try {
            return !this.contains(key, NbtTypes.BYTE_ARRAY) ? new byte[0] : ((NbtByteArray)this.elements.get(key)).getByteArray();
        } catch (ClassCastException classCastException) {
            throw new CrashException(this.createCrashReport(key, NbtTypes.BYTE_ARRAY, classCastException));
        }
    }

    public int[] getIntArray(String key) {
        try {
            return !this.contains(key, NbtTypes.INT_ARRAY) ? new int[0] : ((NbtIntArray)this.elements.get(key)).getIntArray();
        } catch (ClassCastException classCastException) {
            throw new CrashException(this.createCrashReport(key, NbtTypes.INT_ARRAY, classCastException));
        }
    }

    public NbtCompound getCompound(String key) {
        try {
            return !this.contains(key, NbtTypes.COMPOUND) ? new NbtCompound() : (NbtCompound)this.elements.get(key);
        } catch (ClassCastException classCastException) {
            throw new CrashException(this.createCrashReport(key, NbtTypes.COMPOUND, classCastException));
        }
    }

    public NbtList getList(String key, int type) {
        try {
            if (this.getType(key) != NbtTypes.LIST) {
                return new NbtList();
            }

            NbtList nbtList = (NbtList)this.elements.get(key);
            return nbtList.size() > 0 && nbtList.getElementType() != type ? new NbtList() : nbtList;
        } catch (ClassCastException classCastException) {
            throw new CrashException(this.createCrashReport(key, NbtTypes.LIST, classCastException));
        }
    }

    public boolean getBoolean(String key) {
        return this.getByte(key) != 0;
    }

    public void remove(String key) {
        this.elements.remove(key);
    }

    @Override
    public String toString() {
        StringBuilder stringBuilder = new StringBuilder("{");

        for (Entry<String, NbtElement> entry : this.elements.entrySet()) {
            if (stringBuilder.length() != 1) {
                stringBuilder.append(',');
            }

            stringBuilder.append(entry.getKey()).append(':').append(entry.getValue());
        }

        return stringBuilder.append('}').toString();
    }

    @Override
    public boolean isEmpty() {
        return this.elements.isEmpty();
    }

    private CrashReport createCrashReport(String key, int expectedType, ClassCastException exception) {
        CrashReport crashReport = CrashReport.of(exception, "Reading NBT data");
        CrashReportCategory crashReportCategory = crashReport.addCategory("Corrupt NBT tag", 1);
        crashReportCategory.add("Tag type found", new Callable<String>() {
            public String call() throws Exception {
                return NbtElement.TYPE_NAMES[NbtCompound.this.elements.get(key).getType()];
            }
        });
        crashReportCategory.add("Tag type expected", new Callable<String>() {
            public String call() throws Exception {
                return NbtElement.TYPE_NAMES[expectedType];
            }
        });
        crashReportCategory.add("Tag name", key);
        return crashReport;
    }

    @Override
    public NbtElement copy() {
        NbtCompound nbtCompound = new NbtCompound();

        for (String string : this.elements.keySet()) {
            nbtCompound.put(string, this.elements.get(string).copy());
        }

        return nbtCompound;
    }

    @Override
    public boolean equals(Object object) {
        if (super.equals(object)) {
            NbtCompound nbtCompound = (NbtCompound)object;
            return this.elements.entrySet().equals(nbtCompound.elements.entrySet());
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return super.hashCode() ^ this.elements.hashCode();
    }

    private static void writeElement(String key, NbtElement element, DataOutput output) throws IOException {
        output.writeByte(element.getType());
        if (element.getType() != 0) {
            output.writeUTF(key);
            element.write(output);
        }
    }

    private static byte readByte(DataInput input, NbtReadLimiter limiter) throws IOException {
        return input.readByte();
    }

    private static String readString(DataInput input, NbtReadLimiter limiter) throws IOException {
        return input.readUTF();
    }

    static NbtElement createElement(byte type, String key, DataInput input, int depth, NbtReadLimiter limiter) throws IOException {
        NbtElement nbtElement = NbtElement.create(type);

        try {
            nbtElement.read(input, depth, limiter);
            return nbtElement;
        } catch (IOException iOException) {
            CrashReport crashReport = CrashReport.of(iOException, "Loading NBT data");
            CrashReportCategory crashReportCategory = crashReport.addCategory("NBT Tag");
            crashReportCategory.add("Tag name", key);
            crashReportCategory.add("Tag type", type);
            throw new CrashException(crashReport);
        }
    }

    public void merge(NbtCompound nbt) {
        for (String string : nbt.elements.keySet()) {
            NbtElement nbtElement = nbt.elements.get(string);
            if (nbtElement.getType() == NbtTypes.COMPOUND) {
                if (this.contains(string, NbtTypes.COMPOUND)) {
                    NbtCompound nbtCompound = this.getCompound(string);
                    nbtCompound.merge((NbtCompound)nbtElement);
                } else {
                    this.put(string, nbtElement.copy());
                }
            } else {
                this.put(string, nbtElement.copy());
            }
        }
    }
}
