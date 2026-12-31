package net.minecraft.world.storage;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtShort;
import net.minecraft.world.saveddata.SavedData;

public class SavedDataStorage {
    private WorldStorage storage;
    protected Map<String, SavedData> savedDataById = Maps.newHashMap();
    private List<SavedData> savedData = Lists.newArrayList();
    private Map<String, Short> idCounts = Maps.newHashMap();

    public SavedDataStorage(WorldStorage storage) {
        this.storage = storage;
        this.loadIdCounts();
    }

    public SavedData load(Class<? extends SavedData> type, String id) {
        SavedData savedData = this.savedDataById.get(id);
        if (savedData != null) {
            return savedData;
        }

        if (this.storage != null) {
            try {
                File file = this.storage.getDataFile(id);
                if (file != null && file.exists()) {
                    try {
                        savedData = type.getConstructor(String.class).newInstance(id);
                    } catch (Exception exception) {
                        throw new RuntimeException("Failed to instantiate " + type.toString(), exception);
                    }

                    FileInputStream fileInputStream = new FileInputStream(file);
                    NbtCompound nbtCompound = NbtIo.readCompressed(fileInputStream);
                    fileInputStream.close();
                    savedData.readNbt(nbtCompound.getCompound("data"));
                }
            } catch (Exception exception2) {
                exception2.printStackTrace();
            }
        }

        if (savedData != null) {
            this.savedDataById.put(id, savedData);
            this.savedData.add(savedData);
        }

        return savedData;
    }

    public void set(String id, SavedData data) {
        if (this.savedDataById.containsKey(id)) {
            this.savedData.remove(this.savedDataById.remove(id));
        }

        this.savedDataById.put(id, data);
        this.savedData.add(data);
    }

    public void save() {
        for (int i = 0; i < this.savedData.size(); i++) {
            SavedData savedData = this.savedData.get(i);
            if (savedData.isDirty()) {
                this.save(savedData);
                savedData.setDirty(false);
            }
        }
    }

    private void save(SavedData data) {
        if (this.storage != null) {
            try {
                File file = this.storage.getDataFile(data.id);
                if (file != null) {
                    NbtCompound nbtCompound = new NbtCompound();
                    data.writeNbt(nbtCompound);
                    NbtCompound nbtCompound2 = new NbtCompound();
                    nbtCompound2.put("data", nbtCompound);
                    FileOutputStream fileOutputStream = new FileOutputStream(file);
                    NbtIo.writeCompressed(nbtCompound2, fileOutputStream);
                    fileOutputStream.close();
                }
            } catch (Exception exception) {
                exception.printStackTrace();
            }
        }
    }

    private void loadIdCounts() {
        try {
            this.idCounts.clear();
            if (this.storage == null) {
                return;
            }

            File file = this.storage.getDataFile("idcounts");
            if (file != null && file.exists()) {
                DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file));
                NbtCompound nbtCompound = NbtIo.read(dataInputStream);
                dataInputStream.close();

                for (String string : nbtCompound.getKeys()) {
                    NbtElement nbtElement = nbtCompound.get(string);
                    if (nbtElement instanceof NbtShort) {
                        NbtShort nbtShort = (NbtShort)nbtElement;
                        String string2 = string;
                        short s = nbtShort.getShort();
                        this.idCounts.put(string2, s);
                    }
                }
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public int getNextCount(String id) {
        Short short_ = this.idCounts.get(id);
        if (short_ == null) {
            short_ = (short)0;
        } else {
            short_ = (short)(short_ + 1);
        }

        this.idCounts.put(id, short_);
        if (this.storage == null) {
            return short_;
        }

        try {
            File file = this.storage.getDataFile("idcounts");
            if (file != null) {
                NbtCompound nbtCompound = new NbtCompound();

                for (String string : this.idCounts.keySet()) {
                    short s = this.idCounts.get(string);
                    nbtCompound.putShort(string, s);
                }

                DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file));
                NbtIo.write(nbtCompound, dataOutputStream);
                dataOutputStream.close();
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }

        return short_;
    }
}
