package dev.dr6m6.asciispacemini;

import java.io.BufferedOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;

// Emit raw RGB frames from the Android renderer for the README.
public final class Demo {
    public static void main(String[] args) throws Exception {
        Scene scene=new Scene();
        scene.shape=Integer.parseInt(args[0]);
        scene.palette(Scene.COLORS[Integer.parseInt(args[1])]);
        scene.snow=0;
        int frames=Integer.parseInt(args[2]);
        double period=2*Math.PI/new double[]{1.7,3.8,.32,1.6,.86,1.85}[scene.shape];
        byte[] grids=Files.readAllBytes(Paths.get("build/grids"));
        Renderer renderer=new Renderer(grids,1080,1080);
        byte[] rgb=new byte[renderer.pixels.length*3];
        try (BufferedOutputStream stream=new BufferedOutputStream(System.out)) {
            for (int i=0;i<frames;i++) {
                renderer.draw(scene,null,period*i/frames,0);
                int pos=0;
                for (int pixel:renderer.pixels) {
                    rgb[pos++]=(byte)(pixel>>16);
                    rgb[pos++]=(byte)(pixel>>8);
                    rgb[pos++]=(byte)pixel;
                }
                stream.write(rgb);
            }
        }
    }
}
