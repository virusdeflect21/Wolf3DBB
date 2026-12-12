package com.bbwolf.desktop;

import com.bbwolf.DataSource;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** Reads game data files from a directory on the desktop. */
public class FileDataSource implements DataSource {

    private final File dir;

    public FileDataSource(File dir) {
        this.dir = dir;
    }

    public byte[] read(String name) throws IOException {
        File f = new File(dir, name);
        if (!f.exists()) {
            return null;
        }
        FileInputStream in = new FileInputStream(f);
        try {
            byte[] data = new byte[(int) f.length()];
            int pos = 0;
            while (pos < data.length) {
                int n = in.read(data, pos, data.length - pos);
                if (n < 0) {
                    break;
                }
                pos += n;
            }
            return data;
        } finally {
            in.close();
        }
    }
}
