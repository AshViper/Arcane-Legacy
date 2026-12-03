package com.arcanelegacy.forge.magic;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.entity.DomainCircleEntity;
import com.arcanelegacy.fx.DomainVfxParams;
import com.arcanelegacy.spell.ArtSpell;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.spell.Spells;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import java.util.Locale;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** デバッグ用: /arcanelegacy vfx <属性> [tick] で領域の演出だけを再生する（効果は無い）。 */
public final class VfxCommand {
    private VfxCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var vfx = Commands.literal("vfx");
        for (Element element : Element.values()) {
            vfx.then(Commands.literal(element.name().toLowerCase(Locale.ROOT))
                    .executes(c -> play(c, element, DomainVfxParams.DEBUG_TICKS))
                    .then(Commands.argument("ticks", IntegerArgumentType.integer(240, 2400))
                            .executes(c -> play(c, element, IntegerArgumentType.getInteger(c, "ticks")))));
        }
        event.getDispatcher().register(Commands.literal(ArcaneLegacy.MOD_ID)
                .requires(source -> source.hasPermission(2))
                .then(vfx));
    }

    private static int play(CommandContext<CommandSourceStack> context, Element element, int ticks) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ArtSpell art = Spells.art(Spells.CHRONO_DOMAIN);
        DomainCircleEntity.spawn(player.serverLevel(), player, element, art.radius(), ticks);
        return 1;
    }
}
