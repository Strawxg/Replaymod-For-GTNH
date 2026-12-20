param([Parameter(Mandatory)][string]$Classes)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot/../..").Path
$bin = "$root/jdk-8/jdk1.8.0_513/bin"
$classes = (Resolve-Path $Classes).Path
$out = (New-Item -ItemType Directory -Path (Join-Path (Split-Path $classes) ('probe-' + [guid]::NewGuid()))).FullName
$cp = "$out;$classes;$root/replaymod-1.7.10-2.5.2.jar"
# Use the compiled production callback and real Mixin callback API, without launching Minecraft.
@{
    Entity = 'package net.minecraft.entity; public class Entity {}'
    EntityPlayer = 'package net.minecraft.entity.player; public class EntityPlayer extends net.minecraft.entity.Entity {}'
    CameraEntity = 'package com.replaymod.replay.camera; public class CameraEntity extends net.minecraft.entity.player.EntityPlayer {}'
    Probe = @'
import com.gtnh.replaycompat.mixin.MixinReplayCameraNoRender;
import com.replaymod.replay.camera.CameraEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.lang.reflect.Method;
public class Probe extends MixinReplayCameraNoRender {
    public static void main(String[] args) throws Exception {
        Method hook = MixinReplayCameraNoRender.class.getDeclaredMethod("replaycompat$skipCameraRender",
                Entity.class, float.class, CallbackInfoReturnable.class);
        hook.setAccessible(true);
        Probe manager = new Probe();
        for (Entity e : new Entity[]{new Entity(), new EntityPlayer(), new CameraEntity(),
                new CameraEntity(), new EntityPlayer(), new Entity()}) {
            CallbackInfoReturnable<Boolean> ci = new CallbackInfoReturnable<Boolean>("renderEntitySimple", true, true);
            hook.invoke(manager, e, 0.5f, ci);
            boolean camera = e instanceof CameraEntity;
            if (ci.isCancelled() != camera || ci.getReturnValueZ() == camera) throw new AssertionError(e);
        }
        System.out.println("PASS camera x2; player and entity unchanged before/after");
    }
}
'@
}.GetEnumerator() | ForEach-Object { Set-Content "$out/$($_.Key).java" $_.Value -Encoding ascii }
& "$bin/javac.exe" -proc:none -cp $cp -d $out (Get-ChildItem "$out/*.java").FullName
if ($LASTEXITCODE) { throw 'Probe compilation failed' }
& "$bin/java.exe" -cp $cp Probe
if ($LASTEXITCODE) { throw 'Probe failed' }
