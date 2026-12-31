package net.minecraft.nbt;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;

public class NbtIo {
    public static NbtCompound readCompressed(InputStream is) throws IOException {
        DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(is)));

        try {
            return read(dataInputStream, NbtReadLimiter.UNLIMITED);
        } finally {
            dataInputStream.close();
        }
    }

    public static void writeCompressed(NbtCompound nbt, OutputStream os) throws IOException {
        DataOutputStream dataOutputStream = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(os)));

        try {
            write(nbt, dataOutputStream);
        } finally {
            dataOutputStream.close();
        }
    }

    public static void writeSafely(NbtCompound nbt, File file) throws IOException {
        File file2 = new File(file.getAbsolutePath() + "_tmp");
        if (file2.exists()) {
            file2.delete();
        }

        write(nbt, file2);
        if (file.exists()) {
            file.delete();
        }

        if (file.exists()) {
            throw new IOException("Failed to delete " + file);
        }

        file2.renameTo(file);
    }

    public static void write(NbtCompound nbt, File file) throws IOException {
        DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file));

        try {
            write(nbt, dataOutputStream);
        } finally {
            dataOutputStream.close();
        }
    }

    public static NbtCompound read(File file) throws IOException {
        if (!file.exists()) {
            return null;
        }

        DataInputStream dataInputStream = new DataInputStream(new FileInputStream(file));

        try {
            return read(dataInputStream, NbtReadLimiter.UNLIMITED);
        } finally {
            dataInputStream.close();
        }
    }

    public static NbtCompound read(DataInputStream is) throws IOException {
        return read(is, NbtReadLimiter.UNLIMITED);
    }

    public static NbtCompound read(DataInput input, NbtReadLimiter limiter) throws IOException {
        NbtElement nbtElement = read(input, 0, limiter);
        if (nbtElement instanceof NbtCompound) {
            return (NbtCompound)nbtElement;
        } else {
            throw new IOException("Root tag must be a named compound tag");
        }
    }

    public static void write(NbtCompound nbt, DataOutput output) throws IOException {
        write((NbtElement)nbt, output);
    }

    private static void write(NbtElement nbt, DataOutput output) throws IOException {
        output.writeByte(nbt.getType());
        if (nbt.getType() != 0) {
            output.writeUTF("");
            nbt.write(output);
        }
    }

    private static NbtElement read(DataInput input, int depth, NbtReadLimiter limiter) throws IOException {
        byte b = input.readByte();
        if (b == 0) {
            return new NbtEnd();
        }

        input.readUTF();
        NbtElement nbtElement = NbtElement.create(b);

        try {
            nbtElement.read(input, depth, limiter);
            return nbtElement;
        } catch (IOException iOException) {
            CrashReport crashReport = CrashReport.of(iOException, "Loading NBT data");
            CrashReportCategory crashReportCategory = crashReport.addCategory("NBT Tag");
            crashReportCategory.add("Tag name", "[UNNAMED TAG]");
            crashReportCategory.add("Tag type", b);
            throw new CrashException(crashReport);
        }
    }
}
