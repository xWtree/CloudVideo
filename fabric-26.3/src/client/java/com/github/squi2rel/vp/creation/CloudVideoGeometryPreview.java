package com.github.squi2rel.vp.creation;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

final class CloudVideoGeometryPreview {
    private final int x, y, width, height;
    private final List<Line> grid = new ArrayList<>();
    private final List<Line> shape = new ArrayList<>();
    private final List<Point> points = new ArrayList<>();
    private final boolean bounds;

    CloudVideoGeometryPreview(int x, int y, int width, int height, List<Vector3f> vertices, boolean bounds) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.bounds = bounds;
        int horizon = y + height * 2 / 3;
        int center = x + width / 2;
        for (int column = 1; column < 13; column++) {
            int gridX = x + width * column / 13;
            grid.add(new Line(gridX, y + 2, gridX, horizon));
            grid.add(new Line(center + (gridX - center) / 3, horizon, gridX, y + height - 2));
        }
        for (int row = 1; row < 7; row++) {
            int gridY = y + (horizon - y) * row / 7;
            grid.add(new Line(x + 2, gridY, x + width - 2, gridY));
        }
        grid.add(new Line(x + 2, horizon, x + width - 2, horizon));
        for (int row = 1; row < 4; row++) {
            int gridY = horizon + (y + height - horizon) * row * row / 16;
            grid.add(new Line(x + 2, gridY, x + width - 2, gridY));
        }
        project(vertices);
        if (bounds && points.size() == 8) {
            for (int i = 0; i < 8; i++) {
                for (int axis = 1; axis <= 4; axis *= 2) {
                    if ((i & axis) == 0) join(i, i | axis);
                }
            }
        } else if (points.size() >= 2) {
            for (int i = 1; i < points.size(); i++) join(i - 1, i);
            if (points.size() >= 3) join(points.size() - 1, 0);
        }
    }

    private void project(List<Vector3f> vertices) {
        if (vertices.isEmpty()) return;
        float minX = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        var coordinates = new ArrayList<float[]>(vertices.size());
        // 先减去世界坐标原点，再做斜投影，避免离原点很远时损失精度。
        Vector3f origin = vertices.getFirst();
        for (Vector3f vertex : vertices) {
            float vx = vertex.x - origin.x;
            float vy = vertex.y - origin.y;
            float vz = vertex.z - origin.z;
            float px = 0.92f * vx - 0.48f * vz;
            float py = -vy - 0.14f * vx - 0.24f * vz;
            coordinates.add(new float[]{px, py});
            minX = Math.min(minX, px);
            minY = Math.min(minY, py);
            maxX = Math.max(maxX, px);
            maxY = Math.max(maxY, py);
        }
        float scale = Math.min(width * 0.62f / Math.max(0.5f, maxX - minX),
                height * 0.69f / Math.max(0.5f, maxY - minY));
        for (float[] coordinate : coordinates) {
            int px = Math.round(x + width * 0.5f + (coordinate[0] - (minX + maxX) / 2) * scale);
            int py = Math.round(y + height * 0.48f + (coordinate[1] - (minY + maxY) / 2) * scale);
            points.add(new Point(px, py));
        }
    }

    private void join(int from, int to) {
        Point a = points.get(from);
        Point b = points.get(to);
        shape.add(new Line(a.x, a.y, b.x, b.y));
    }

    void draw(GuiGraphicsExtractor graphics, Identifier texture, Font font) {
        card(graphics, x, y, width, height, BASE);
        for (Line line : grid) line.draw(graphics, LINE);
        if (!bounds && points.size() == 4) drawSurface(graphics, texture);
        for (Line line : shape) line.draw(graphics, ACCENT);
        for (Point point : points) rounded(graphics, point.x - 2, point.y - 2, 5, 5, TEXT);
        String[] axes = {"Y", "X", "Z"};
        for (int i = 0; i < axes.length; i++) {
            int axisX = x + 17 + i * 22;
            rounded(graphics, axisX, y + height - 32, 17, 17, CARD);
            label(graphics, font, Component.literal(axes[i]), axisX + 4, y + height - 26, 15, MUTED);
        }
    }

    private void drawSurface(GuiGraphicsExtractor graphics, Identifier texture) {
        Point a = points.get(0);
        Point b = points.get(1);
        Point d = points.get(3);
        Point c = points.get(2);
        // 共面平行四边形使用同一张播放纹理。非矩形自由顶点仍按真实边界绘制。
        if (Math.abs(a.x + c.x - b.x - d.x) > 2 || Math.abs(a.y + c.y - b.y - d.y) > 2) return;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.mul(new org.joml.Matrix3x2f((b.x - a.x) / 128f, (b.y - a.y) / 128f,
                (d.x - a.x) / 72f, (d.y - a.y) / 72f, a.x, a.y));
        if (texture == null) {
            graphics.fill(0, 0, 128, 72, VpUiRenderer.withAlpha(FOCUS, 0x77));
        } else {
            graphics.blit(texture, 0, 0, 128, 72, 0, 1, 0, 1);
            graphics.fill(0, 0, 128, 72, VpUiRenderer.withAlpha(BASE, 0x57));
        }
        pose.popMatrix();
    }

    private record Line(int x, int y, int endX, int endY, int length, float angle) {
        Line(int x, int y, int endX, int endY) {
            this(x, y, endX, endY, Math.max(1, (int) Math.round(Math.hypot(endX - x, endY - y))),
                    (float) Math.atan2(endY - y, endX - x));
        }

        void draw(GuiGraphicsExtractor graphics, int color) {
            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(x, y).rotate(angle);
            rounded(graphics, 0, -1, length, 2, color);
            pose.popMatrix();
        }
    }

    private record Point(int x, int y) {}
}
