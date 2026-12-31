package net.minecraft.entity.data;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Rotation;
import org.apache.commons.lang3.ObjectUtils;

public class SyncedData {
    private final Entity entity;
    private boolean empty = true;
    private static final Map<Class<?>, Integer> DATA_TYPES = Maps.newHashMap();
    private final Map<Integer, SyncedData.Entry> entries = Maps.newHashMap();
    private boolean dirty;
    private ReadWriteLock lock = new ReentrantReadWriteLock();

    public SyncedData(Entity entity) {
        this.entity = entity;
    }

    public <T> void register(int id, T value) {
        Integer integer = DATA_TYPES.get(value.getClass());
        if (integer == null) {
            throw new IllegalArgumentException("Unknown data type: " + value.getClass());
        }

        if (id > 31) {
            throw new IllegalArgumentException("Data value id is too big with " + id + "! (Max is " + 31 + ")");
        }

        if (this.entries.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate id value for " + id + "!");
        }

        SyncedData.Entry entry = new SyncedData.Entry(integer, id, value);
        this.lock.writeLock().lock();
        this.entries.put(id, entry);
        this.lock.writeLock().unlock();
        this.empty = false;
    }

    public void add(int type, int id) {
        SyncedData.Entry entry = new SyncedData.Entry(id, type, null);
        this.lock.writeLock().lock();
        this.entries.put(type, entry);
        this.lock.writeLock().unlock();
        this.empty = false;
    }

    public byte getByte(int id) {
        return (Byte)this.getEntry(id).getValue();
    }

    public short getShort(int id) {
        return (Short)this.getEntry(id).getValue();
    }

    public int getInt(int id) {
        return (Integer)this.getEntry(id).getValue();
    }

    public float getFloat(int id) {
        return (Float)this.getEntry(id).getValue();
    }

    public String getString(int id) {
        return (String)this.getEntry(id).getValue();
    }

    public ItemStack getItem(int id) {
        return (ItemStack)this.getEntry(id).getValue();
    }

    private SyncedData.Entry getEntry(int id) {
        this.lock.readLock().lock();

        SyncedData.Entry entry;
        try {
            entry = this.entries.get(id);
        } catch (Throwable throwable) {
            CrashReport crashReport = CrashReport.of(throwable, "Getting synched entity data");
            CrashReportCategory crashReportCategory = crashReport.addCategory("Synched entity data");
            crashReportCategory.add("Data ID", id);
            throw new CrashException(crashReport);
        }

        this.lock.readLock().unlock();
        return entry;
    }

    public Rotation getRotation(int id) {
        return (Rotation)this.getEntry(id).getValue();
    }

    public <T> void update(int id, T value) {
        SyncedData.Entry entry = this.getEntry(id);
        if (ObjectUtils.notEqual(value, entry.getValue())) {
            entry.setValue(value);
            this.entity.onDataValueChanged(id);
            entry.setDirty(true);
            this.dirty = true;
        }
    }

    public void markDirty(int id) {
        this.getEntry(id).dirty = true;
        this.dirty = true;
    }

    public boolean isDirty() {
        return this.dirty;
    }

    public static void write(List<SyncedData.Entry> entries, PacketByteBuf buffer) throws IOException {
        if (entries != null) {
            for (SyncedData.Entry entry : entries) {
                writeEntry(buffer, entry);
            }
        }

        buffer.writeByte(127);
    }

    public List<SyncedData.Entry> collectDirty() {
        List<SyncedData.Entry> list = null;
        if (this.dirty) {
            this.lock.readLock().lock();

            for (SyncedData.Entry entry : this.entries.values()) {
                if (entry.isDirty()) {
                    entry.setDirty(false);
                    if (list == null) {
                        list = Lists.newArrayList();
                    }

                    list.add(entry);
                }
            }

            this.lock.readLock().unlock();
        }

        this.dirty = false;
        return list;
    }

    public void write(PacketByteBuf buffer) throws IOException {
        this.lock.readLock().lock();

        for (SyncedData.Entry entry : this.entries.values()) {
            writeEntry(buffer, entry);
        }

        this.lock.readLock().unlock();
        buffer.writeByte(127);
    }

    public List<SyncedData.Entry> getAll() {
        List<SyncedData.Entry> list = null;
        this.lock.readLock().lock();

        for (SyncedData.Entry entry : this.entries.values()) {
            if (list == null) {
                list = Lists.newArrayList();
            }

            list.add(entry);
        }

        this.lock.readLock().unlock();
        return list;
    }

    private static void writeEntry(PacketByteBuf buffer, SyncedData.Entry entry) throws IOException {
        int i = (entry.getType() << 5 | entry.getId() & 31) & 0xFF;
        buffer.writeByte(i);
        switch (entry.getType()) {
            case 0:
                buffer.writeByte((Byte)entry.getValue());
                break;
            case 1:
                buffer.writeShort((Short)entry.getValue());
                break;
            case 2:
                buffer.writeInt((Integer)entry.getValue());
                break;
            case 3:
                buffer.writeFloat((Float)entry.getValue());
                break;
            case 4:
                buffer.writeString((String)entry.getValue());
                break;
            case 5:
                ItemStack itemStack = (ItemStack)entry.getValue();
                buffer.writeItem(itemStack);
                break;
            case 6:
                BlockPos blockPos = (BlockPos)entry.getValue();
                buffer.writeInt(blockPos.getX());
                buffer.writeInt(blockPos.getY());
                buffer.writeInt(blockPos.getZ());
                break;
            case 7:
                Rotation rotation = (Rotation)entry.getValue();
                buffer.writeFloat(rotation.getPitch());
                buffer.writeFloat(rotation.getYaw());
                buffer.writeFloat(rotation.getRoll());
        }
    }

    public static List<SyncedData.Entry> read(PacketByteBuf buffer) throws IOException {
        List<SyncedData.Entry> list = null;

        for (int i = buffer.readByte(); i != 127; i = buffer.readByte()) {
            if (list == null) {
                list = Lists.newArrayList();
            }

            int j = (i & 224) >> 5;
            int k = i & 31;
            SyncedData.Entry entry = null;
            switch (j) {
                case 0:
                    entry = new SyncedData.Entry(j, k, buffer.readByte());
                    break;
                case 1:
                    entry = new SyncedData.Entry(j, k, buffer.readShort());
                    break;
                case 2:
                    entry = new SyncedData.Entry(j, k, buffer.readInt());
                    break;
                case 3:
                    entry = new SyncedData.Entry(j, k, buffer.readFloat());
                    break;
                case 4:
                    entry = new SyncedData.Entry(j, k, buffer.readString(32767));
                    break;
                case 5:
                    entry = new SyncedData.Entry(j, k, buffer.readItem());
                    break;
                case 6:
                    int l = buffer.readInt();
                    int m = buffer.readInt();
                    int n = buffer.readInt();
                    entry = new SyncedData.Entry(j, k, new BlockPos(l, m, n));
                    break;
                case 7:
                    float f = buffer.readFloat();
                    float g = buffer.readFloat();
                    float h = buffer.readFloat();
                    entry = new SyncedData.Entry(j, k, new Rotation(f, g, h));
            }

            list.add(entry);
        }

        return list;
    }

    public void update(List<SyncedData.Entry> entries) {
        this.lock.writeLock().lock();

        for (SyncedData.Entry entry : entries) {
            SyncedData.Entry entry2 = this.entries.get(entry.getId());
            if (entry2 != null) {
                entry2.setValue(entry.getValue());
                this.entity.onDataValueChanged(entry.getId());
            }
        }

        this.lock.writeLock().unlock();
        this.dirty = true;
    }

    public boolean isEmpty() {
        return this.empty;
    }

    public void markClean() {
        this.dirty = false;
    }

    static {
        DATA_TYPES.put(Byte.class, 0);
        DATA_TYPES.put(Short.class, 1);
        DATA_TYPES.put(Integer.class, 2);
        DATA_TYPES.put(Float.class, 3);
        DATA_TYPES.put(String.class, 4);
        DATA_TYPES.put(ItemStack.class, 5);
        DATA_TYPES.put(BlockPos.class, 6);
        DATA_TYPES.put(Rotation.class, 7);
    }

    public static class Entry {
        private final int type;
        private final int id;
        private Object value;
        private boolean dirty;

        public Entry(int type, int id, Object value) {
            this.id = id;
            this.value = value;
            this.type = type;
            this.dirty = true;
        }

        public int getId() {
            return this.id;
        }

        public void setValue(Object value) {
            this.value = value;
        }

        public Object getValue() {
            return this.value;
        }

        public int getType() {
            return this.type;
        }

        public boolean isDirty() {
            return this.dirty;
        }

        public void setDirty(boolean dirty) {
            this.dirty = dirty;
        }
    }
}
