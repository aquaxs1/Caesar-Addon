package com.mojang.blocklist;
/** Test-only stand-in for Mojang's blocklist library. */
public interface BlockListSupplier { java.util.function.Predicate<String> createBlockList(); }
