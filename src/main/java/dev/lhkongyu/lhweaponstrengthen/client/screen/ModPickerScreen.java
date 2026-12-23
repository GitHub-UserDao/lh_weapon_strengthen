package dev.lhkongyu.lhweaponstrengthen.client.screen;

import dev.lhkongyu.lhweaponstrengthen.api.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class ModPickerScreen extends Screen {
    private final List<Map.Entry<String,String>> mods;
    private int page;

    private ModPickerScreen(Map<String,String> labels) {
        super(Component.translatable("lhweaponstrengthen.config_editor.select_mod"));
        mods = List.copyOf(new TreeMap<>(labels).entrySet());
    }
    public static void open(Map<String,String> labels) {
        Minecraft.getInstance().setScreen(new ModPickerScreen(labels));
    }

    @Override protected void init() {
        int count = Math.max(1,(height-110)/25);
        int pages = Math.max(1,(mods.size()+count-1)/count);
        page = Math.min(page,pages-1);
        int w = Math.min(238,width-30), left = (width-w)/2;
        int top = (height-Math.min(count,mods.size())*25)/2;
        for (int i=page*count;i<Math.min((page+1)*count,mods.size());i++) {
            var entry=mods.get(i);
            addRenderableWidget(Button.builder(Component.translatableWithFallback(entry.getValue(), entry.getValue()),
                    b -> ConfigModules.select(entry.getKey())).bounds(left,top+(i%count)*25,w,20).build());
        }
        if (pages>1) {
            addRenderableWidget(Button.builder(Component.literal("<"),b->{page--;rebuildWidgets();})
                    .bounds(left,height-36,40,20).build()).active=page>0;
            addRenderableWidget(Button.builder(Component.literal(">"),b->{page++;rebuildWidgets();})
                    .bounds(left+w-40,height-36,40,20).build()).active=page+1<pages;
        }
    }

    @Override public void render(GuiGraphics gg,int x,int y,float partial) {
        renderBackground(gg);
        gg.drawCenteredString(font,title,width/2,24,0xffe6bc);
        super.render(gg,x,y,partial);
    }
    @Override public boolean isPauseScreen() { return false; }
}
