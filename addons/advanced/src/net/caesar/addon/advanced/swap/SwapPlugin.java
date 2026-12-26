package net.caesar.addon.advanced.swap;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Replaces the bytecode of selected Anubis classes with the patched versions shipped in this addon
 * (resources under /caesar_advanced_swap/). Each target has an empty mixin so this plugin gets the class.
 */
public final class SwapPlugin implements IMixinConfigPlugin {
    private static final String ROOT = "/caesar_advanced_swap/";
    /** Methods the addon calls although Anubis keeps them to itself. OpenMixin brings these classes here. */
    private static final Map<String, Set<String>> OPEN = Map.of(
        "net.anubis.client.module.ClientModule", Set.of("addSetting", "requestDisable"),
        "net.anubis.client.gui.ThemeImages", Set.of("decode"));

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    /** Before the other mixins are applied: swapping afterwards would throw away what they put into the class. */
    @Override
    public void preApply(String targetClassName, ClassNode target, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.contains(".swap.")) {
            swap(targetClassName, target);
        }
        for (MethodNode method : target.methods) {
            if (OPEN.getOrDefault(targetClassName, Set.of()).contains(method.name)) {
                method.access = method.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PUBLIC;
            }
        }
    }

    private static void swap(String targetClassName, ClassNode target) {
        String path = ROOT + targetClassName.replace('.', '/') + ".bin";
        ClassNode patched = new ClassNode();
        try (InputStream in = SwapPlugin.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing patched class " + path);
            }
            new ClassReader(in.readAllBytes()).accept(patched, 0);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Couldn't read patched class " + path, e);
        }
        if (!patched.name.equals(target.name)) {
            throw new IllegalStateException("Patched class " + patched.name + " doesn't match " + target.name);
        }
        target.access = patched.access;
        target.superName = patched.superName;
        target.interfaces = patched.interfaces;
        target.signature = patched.signature;
        target.fields = patched.fields;
        target.methods = patched.methods;
        target.innerClasses = patched.innerClasses;
        target.nestHostClass = patched.nestHostClass;
        target.nestMembers = patched.nestMembers;
        target.permittedSubclasses = patched.permittedSubclasses;
        target.recordComponents = patched.recordComponents;
        target.outerClass = patched.outerClass;
        target.outerMethod = patched.outerMethod;
        target.outerMethodDesc = patched.outerMethodDesc;
        target.visibleAnnotations = patched.visibleAnnotations;
        target.invisibleAnnotations = patched.invisibleAnnotations;
        target.visibleTypeAnnotations = patched.visibleTypeAnnotations;
        target.invisibleTypeAnnotations = patched.invisibleTypeAnnotations;
    }
}
