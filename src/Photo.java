package dev.dr6m6.asciispacemini;

import java.io.*;

final class Photo {
    static final int LIMIT=1440;
    final int w,h;
    final byte[] gray;

    Photo(int w,int h) throws IOException {
        if (w<=0 || h<=0 || w>LIMIT || h>LIMIT) throw new IOException("invalid dimensions");
        this.w=w; this.h=h; gray=new byte[w*h];
    }

    void save(File file) throws IOException {
        try (DataOutputStream out=new DataOutputStream(new FileOutputStream(file))) {
            out.writeInt(w); out.writeInt(h); out.write(gray);
        }
    }

    static Photo read(File file) throws IOException {
        try (DataInputStream in=new DataInputStream(new FileInputStream(file))) {
            Photo p=new Photo(in.readInt(),in.readInt());
            in.readFully(p.gray);
            return p;
        }
    }
}
