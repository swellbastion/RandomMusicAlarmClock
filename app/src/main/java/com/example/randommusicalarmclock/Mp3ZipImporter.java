package com.example.randommusicalarmclock;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class Mp3ZipImporter {
    private Mp3ZipImporter() {
    }

    static int importZip(Context context, Uri uri) throws IOException {
        File musicDir = AlarmStore.musicDirectory(context);
        clearDirectory(musicDir);

        int imported = 0;
        InputStream input = context.getContentResolver().openInputStream(uri);
        if (input == null) {
            throw new IOException("Could not open selected zip file.");
        }

        byte[] buffer = new byte[8192];
        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory() || !entry.getName().toLowerCase(Locale.US).endsWith(".mp3")) {
                    zip.closeEntry();
                    continue;
                }

                String filename = safeFilename(entry.getName(), imported);
                File output = uniqueFile(musicDir, filename);
                try (FileOutputStream out = new FileOutputStream(output)) {
                    int read;
                    while ((read = zip.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                }
                imported++;
                zip.closeEntry();
            }
        }

        AlarmStore.saveTrackCount(context, imported);
        return imported;
    }

    private static void clearDirectory(File dir) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isFile() && !file.delete()) {
                throw new IOException("Could not replace old music file: " + file.getName());
            }
        }
    }

    private static String safeFilename(String entryName, int index) {
        String name = new File(entryName).getName();
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        if (name.length() == 0 || name.equals(".mp3")) {
            name = "track_" + index + ".mp3";
        }
        if (!name.toLowerCase(Locale.US).endsWith(".mp3")) {
            name = name + ".mp3";
        }
        return name;
    }

    private static File uniqueFile(File dir, String filename) {
        File file = new File(dir, filename);
        if (!file.exists()) {
            return file;
        }

        String base = filename.substring(0, filename.length() - 4);
        int index = 1;
        do {
            file = new File(dir, base + "_" + index + ".mp3");
            index++;
        } while (file.exists());
        return file;
    }
}
