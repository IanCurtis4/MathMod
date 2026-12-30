package com.mathmod.assets;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Each piece of a line on a wall shows chalk. A piece that looks at an empty part of its picture is there, and nobody sees it. */
class SurfaceChalkAssetTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/mathmod");

    @Test
    void everyPieceOfALineIsSeen() throws IOException {
        for (String piece : List.of("north", "east", "south", "west", "reach_north", "reach_east", "reach_south", "reach_west")) {
            JsonObject model = JsonParser.parseString(Files.readString(ASSETS.resolve("models/block/surface_chalk_" + piece + ".json"))).getAsJsonObject();
            BufferedImage picture = ImageIO.read(ASSETS.resolve("textures/block/" + model.getAsJsonObject("textures").get("line").getAsString().replace("mathmod:block/", "") + ".png").toFile());
            JsonObject faces = model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces");
            for (String side : List.of("up", "down")) {
                JsonArray uv = faces.getAsJsonObject(side).getAsJsonArray("uv");
                double seen = seen(picture, uv);
                assertTrue(seen > 0.5D, piece + ", " + side + ": only " + seen + " of it is chalk");
            }
        }
    }

    private static double seen(BufferedImage picture, JsonArray uv) {
        double scale = picture.getWidth() / 16.0D;
        int left = (int) (Math.min(uv.get(0).getAsDouble(), uv.get(2).getAsDouble()) * scale);
        int right = (int) (Math.max(uv.get(0).getAsDouble(), uv.get(2).getAsDouble()) * scale);
        int top = (int) (Math.min(uv.get(1).getAsDouble(), uv.get(3).getAsDouble()) * scale);
        int bottom = (int) (Math.max(uv.get(1).getAsDouble(), uv.get(3).getAsDouble()) * scale);
        int chalk = 0;
        for (int x = left; x < right; x++) {
            for (int y = top; y < bottom; y++) {
                chalk += picture.getRGB(x, y) >>> 24 > 127 ? 1 : 0;
            }
        }
        return (double) chalk / ((right - left) * (bottom - top));
    }
}
