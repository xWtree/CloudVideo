package com.github.squi2rel.vp.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Objects;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Intersectionf;
import org.joml.Vector3f;

public final class FrameRenderSnapshot {
    public static final FrameRenderSnapshot EMPTY = new FrameRenderSnapshot(List.of());

    private final List<Command> commands;

    public FrameRenderSnapshot(List<Command> commands) {
        this.commands = List.copyOf(commands);
    }

    public boolean isEmpty() {
        return commands.isEmpty();
    }

    public void submit(SubmitNodeCollector collector) {
        for (int i = 0; i < commands.size(); i++) {
            Command command = commands.get(i);
            collector.order(i).submitCustomGeometry(new PoseStack(), command.renderType(),
                    (pose, consumer) -> emit(command.geometry(), pose, consumer));
        }
    }

    public void draw(RenderTarget target, StagedVertexBuffer vertices) {
        var draws = new ArrayList<StagedVertexBuffer.Draw>(commands.size());
        var pose = new PoseStack().last();
        var layers = new ArrayList<PreparedRenderType>(commands.size());
        try {
            for (Command command : commands) {
                var layer = command.renderType();
                var draw = vertices.appendDraw(layer.format(), layer.primitiveTopology());
                emit(command.geometry(), pose, vertices.getVertexBuilder(draw));
                draws.add(draw);
                layers.add(layer.prepare());
            }
            vertices.upload();
            for (var draw : draws) vertices.requestIndexCount(draw);
            try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "CloudVideo screens", target.getColorTextureView(), Optional.empty(),
                    target.getDepthTextureView(), OptionalDouble.empty())) {
                for (int i = 0; i < draws.size(); i++) {
                    layers.get(i).drawFromBuffer(vertices.getExecuteInfo(draws.get(i)), pass);
                }
            }
        } finally {
            vertices.endDraw();
        }
    }

    public boolean occludes(Vector3f target) {
        var origin = new Vector3f();
        var a = new Vector3f();
        var b = new Vector3f();
        var c = new Vector3f();
        for (Command command : commands) {
            if (!command.occluding()) continue;
            FrameRenderGeometry geometry = command.geometry();
            for (int i = 0; i + 3 < geometry.vertexCount(); i += 4) {
                a.set(geometry.x(i), geometry.y(i), geometry.z(i));
                b.set(geometry.x(i + 1), geometry.y(i + 1), geometry.z(i + 1));
                c.set(geometry.x(i + 2), geometry.y(i + 2), geometry.z(i + 2));
                if (blocks(origin, target, a, b, c)) return true;
                b.set(c);
                c.set(geometry.x(i + 3), geometry.y(i + 3), geometry.z(i + 3));
                if (blocks(origin, target, a, b, c)) return true;
            }
        }
        return false;
    }

    private static boolean blocks(Vector3f origin, Vector3f target, Vector3f a, Vector3f b, Vector3f c) {
        float distance = Intersectionf.intersectRayTriangle(origin, target, a, b, c, 0.00001f);
        return distance > 0 && distance < .9999f;
    }

    private static void emit(FrameRenderGeometry geometry, PoseStack.Pose pose, VertexConsumer consumer) {
        for (int vertex = 0; vertex < geometry.vertexCount(); vertex++) {
            consumer.addVertex(pose, geometry.x(vertex), geometry.y(vertex), geometry.z(vertex))
                    .setColor(geometry.color(vertex));
            if (geometry.has(vertex, FrameRenderGeometry.UV)) {
                consumer.setUv(geometry.u(vertex), geometry.v(vertex));
            }
            if (geometry.has(vertex, FrameRenderGeometry.OVERLAY)) {
                consumer.setOverlay(geometry.overlay(vertex));
            }
            if (geometry.has(vertex, FrameRenderGeometry.LIGHT)) {
                consumer.setLight(geometry.light(vertex));
            }
            if (geometry.has(vertex, FrameRenderGeometry.NORMAL)) {
                consumer.setNormal(pose, geometry.normalX(vertex), geometry.normalY(vertex), geometry.normalZ(vertex));
            }
            if (geometry.has(vertex, FrameRenderGeometry.LINE_WIDTH)) {
                consumer.setLineWidth(geometry.lineWidth(vertex));
            }
        }
    }

    public record Command(RenderType renderType, FrameRenderGeometry geometry, boolean occluding) {
        public Command {
            Objects.requireNonNull(renderType, "renderType");
            Objects.requireNonNull(geometry, "geometry");
        }
    }
}
