package de.mrjulsen.ctt.mixin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.graph.EdgePointStorage;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.signal.TrackEdgePoint;

/**
 * The edge points of a track graph (signals, stations, observers) in concurrent maps. The train worker ticks them
 * (EdgePointStorage.tick) while the server thread adds and removes them, for instance when a chunk with a signal or
 * a station loads: with Create's hash maps that threw a ConcurrentModificationException in the worker, and the
 * railway tick was lost.
 */
@Mixin(value = EdgePointStorage.class, remap = false)
public class EdgePointStorageMixin {

    @Shadow @Final @Mutable
    private Map<EdgePointType<?>, Map<UUID, TrackEdgePoint>> pointsByType;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void ctt$concurrentTypes(CallbackInfo ci) {
        this.pointsByType = new ConcurrentHashMap<>();
    }

    @WrapOperation(
        method = "getMap",
        at = @At(value = "INVOKE", target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;")
    )
    private Object ctt$concurrentPoints(Map<EdgePointType<?>, Map<UUID, TrackEdgePoint>> map, Object type, Function<?, ?> create,
                                        Operation<Object> original) {
        return map.computeIfAbsent((EdgePointType<?>) type, t -> new ConcurrentHashMap<>());
    }
}
