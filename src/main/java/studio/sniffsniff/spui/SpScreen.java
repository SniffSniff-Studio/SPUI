package studio.sniffsniff.spui;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Fabric/Minecraft 26.3 bridge. One tree survives GUI scale and window changes. */
public class SpScreen extends Screen {
    public final Ui ui;
    private long opened,last;

    public SpScreen(String title,Ui ui) {
        super(Component.literal(title));
        this.ui=ui;
    }
    @Override protected void init() {
        ui.resize(width,height);
        opened=last=System.nanoTime();
    }
    @Override public void removed() { ui.blur(); super.removed(); }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        return e.button()==InputConstants.MOUSE_BUTTON_LEFT && ui.down(e.x(),e.y());
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        return e.button()==InputConstants.MOUSE_BUTTON_LEFT && ui.up(e.x(),e.y());
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        return e.button()==InputConstants.MOUSE_BUTTON_LEFT && ui.drag(e.x(),e.y());
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        return ui.scroll(x,y,dy);
    }
    @Override public boolean keyPressed(KeyEvent e) {
        // Translate Minecraft scancodes to the platform-independent Ui key IDs.
        int key=switch(e.key()){
            case InputConstants.KEY_SPACE -> 32;
            case InputConstants.KEY_ESCAPE -> 256;
            case InputConstants.KEY_RETURN,InputConstants.KEY_NUMPADENTER -> 257;
            case InputConstants.KEY_TAB -> 258;
            case InputConstants.KEY_BACKSPACE -> 259;
            case InputConstants.KEY_DELETE -> 261;
            case InputConstants.KEY_RIGHT -> 262;
            case InputConstants.KEY_LEFT -> 263;
            case InputConstants.KEY_DOWN -> 264;
            case InputConstants.KEY_UP -> 265;
            case InputConstants.KEY_HOME -> 268;
            case InputConstants.KEY_END -> 269;
            default -> -1;
        };
        return (key!=-1 && ui.key(key,e.hasShiftDown())) || super.keyPressed(e);
    }
    @Override public boolean charTyped(CharacterEvent e) { return ui.type(e.codepoint()); }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mx,int my,float delta) {
        super.extractRenderState(graphics,mx,my,delta);
        long now=System.nanoTime();
        ui.resize(width,height);
        graphics.fill(0,0,width,height,ui.theme.background());
        ui.render(new Painter(graphics),mx,my,(now-last)*1e-9);
        last=now;
        double fade=Math.max(0,1-(now-opened)/200000000.0);
        if(fade>0) graphics.fill(0,0,width,height,(ui.theme.background()&0xffffff)|((int)(255*fade)<<24));
    }
    private final class Painter implements Ui.Canvas {
        private final GuiGraphicsExtractor g;
        Painter(GuiGraphicsExtractor g) { this.g=g; }
        public void text(String s,int x,int y,int c) { g.text(font,s,x,y,c,false); }
        public int width(String s) { return font.width(s); }
        public void clip(int x,int y,int w,int h) { g.enableScissor(x,y,x+w,y+h); }
        public void pop() { g.disableScissor(); }
        public void image(String id,int x,int y,int w,int h) {
            g.blit(Identifier.parse(id),x,y,x+w,y+h,0,1,0,1);
        }
        public void box(int x,int y,int w,int h,int radius,int a,int b) {
            if(w<=0 || h<=0) return;
            int r=Math.clamp(radius,0,Math.min(w,h)/2);
            for(int i=0;i<r;i++) {
                double d=r-i-.5;
                int inset=(int)Math.round(r-Math.sqrt(r*r-d*d));
                double t=(double)i/h;
                g.fill(x+inset,y+i,x+w-inset,y+i+1,Ui.mix(a,b,t));
                g.fill(x+inset,y+h-i-1,x+w-inset,y+h-i,Ui.mix(b,a,t));
            }
            if(h>2*r) {
                double t=(double)r/h;
                g.fillGradient(x,y+r,x+w,y+h-r,Ui.mix(a,b,t),Ui.mix(b,a,t));
            }
        }
    }
}
