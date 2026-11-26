/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.account;

import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.caesar.client.account.AccountType;
import net.caesar.client.account.Credentials;
import net.caesar.client.mixin.AccessorAccountsMinecraft;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_310;
import net.minecraft.class_320;
import net.minecraft.class_5520;
import net.minecraft.class_7569;
import net.minecraft.class_7574;
import net.minecraft.class_7853;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class GameSession {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    private YggdrasilAuthenticationService mojangAuth;

    GameSession() {
    }

    Prepared prepare(AccountType type, Credentials credentials) {
        UserApiService.UserProperties properties;
        class_310 mc = class_310.method_1551();
        boolean offline = type == AccountType.CRACKED;
        class_320 user = new class_320(credentials.name(), credentials.uuid(), credentials.accessToken(), Optional.empty(), Optional.empty());
        UserApiService api = offline ? UserApiService.OFFLINE : this.mojangAuth(mc).createUserApiService(credentials.accessToken());
        try {
            properties = api.fetchProperties();
        }
        catch (AuthenticationException e) {
            LOGGER.warn("[Caesar] Couldn't fetch user properties for {}", (Object)credentials.name(), (Object)e);
            properties = UserApiService.OFFLINE_PROPERTIES;
        }
        ProfileResult profile = offline ? null : mc.method_73361().comp_837().fetchProfile(credentials.uuid(), true);
        return new Prepared(user, api, properties, profile, offline);
    }

    void apply(Prepared prepared) {
        class_310 mc = class_310.method_1551();
        AccessorAccountsMinecraft game = (AccessorAccountsMinecraft)((Object)mc);
        game.caesar$setUser(prepared.user());
        game.caesar$setUserApiService(prepared.api());
        game.caesar$setUserPropertiesFuture(CompletableFuture.completedFuture(prepared.properties()));
        game.caesar$setProfileFuture(CompletableFuture.completedFuture(prepared.profile()));
        game.caesar$setPlayerSocialManager(new class_5520(mc, prepared.api()));
        game.caesar$setProfileKeyPairManager(prepared.offline() ? class_7853.field_40800 : class_7853.method_46532(prepared.api(), prepared.user(), mc.field_1697.toPath()));
        game.caesar$setReportingContext(class_7574.method_44599(class_7569.method_44586(), prepared.api()));
    }

    private YggdrasilAuthenticationService mojangAuth(class_310 mc) {
        if (this.mojangAuth == null) {
            this.mojangAuth = new YggdrasilAuthenticationService(mc.method_1487());
        }
        return this.mojangAuth;
    }

    @Environment(value=EnvType.CLIENT)
    record Prepared(class_320 user, UserApiService api, UserApiService.UserProperties properties, ProfileResult profile, boolean offline) {
    }
}
