package studio.sniffsniff.spui;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;

/** Minecraft-native layout nodes for screens with dynamic content. */
public final class Layout {
    private Layout() {}
    public enum HorizontalAlignment { LEFT, CENTER, RIGHT }
    public enum VerticalAlignment { TOP, CENTER, BOTTOM }
    public enum CursorStyle { HAND, HORIZONTAL_RESIZE }
    public record Color(int argb) { public static Color ofArgb(int value){return new Color(value);} }
    public record Size(int width,int height) { public static Size of(int w,int h){return new Size(w,h);} }
    public record Insets(int top,int bottom,int left,int right) {
        public static Insets of(int a,int b,int c,int d){return new Insets(a,b,c,d);}
        public static Insets of(int a){return of(a,a,a,a);}
        public static Insets top(int a){return of(a,0,0,0);}
        public static Insets bottom(int a){return of(0,a,0,0);}
        public static Insets vertical(int a){return of(a,a,0,0);}
        int dx(){return left+right;}
        int dy(){return top+bottom;}
    }
    public record Sizing(int mode,int value) {
        public static Sizing fixed(int n){return new Sizing(0,n);}
        public static Sizing fill(int n){return new Sizing(1,n);}
        public static Sizing content(){return new Sizing(2,0);}
        public static Sizing expand(){return new Sizing(3,0);}
        int resolve(int space,IntSupplier measure){
            return Math.max(0,switch(mode){
                case 0 -> value;
                case 1 -> space*value/100;
                case 2 -> measure.getAsInt();
                default -> space;
            });
        }
    }
    public record Positioning(int x,int y,boolean relative) {
        public static Positioning absolute(int x,int y){return new Positioning(x,y,false);}
        public static Positioning relative(int x,int y){return new Positioning(x,y,true);}
    }
    public interface Surface {
        void draw(GuiGraphicsExtractor g,Element n);
        Surface BLANK=(g,n)->{};
        Surface VANILLA_TRANSLUCENT=flat(0x88000000);
        static Surface flat(int color){return (g,n)->g.fill(n.x,n.y,n.x+n.width,n.y+n.height,color);}
    }
    public static class Element {
        public enum FocusSource { MOUSE_CLICK, KEYBOARD_CYCLE }
        protected int x,y,width,height;
        protected boolean hovered,focused;
        protected Flow parent;
        protected Sizing sx=Sizing.content(),sy=Sizing.content();
        protected Insets margin=Insets.of(0);
        protected Positioning pos;
        protected Component hint;
        protected CursorStyle cursor;
        public int x(){return x;} public int y(){return y;}
        public int width(){return width;} public int height(){return height;}
        public int getX(){return x;} public int getY(){return y;}
        public Flow parent(){return parent;}
        public void remove(){if(parent!=null)parent.removeChild(this);}
        public Element sizing(Sizing a,Sizing b){sx=a;sy=b;return this;}
        public Element horizontalSizing(Sizing a){sx=a;return this;}
        public Element verticalSizing(Sizing a){sy=a;return this;}
        public Element margins(Insets m){margin=m;return this;}
        public Element positioning(Positioning p){pos=p;return this;}
        public Element cursorStyle(CursorStyle c){cursor=c;return this;}
        public Element tooltip(Component c){hint=c;return this;}
        public boolean isFocused(){return focused;}
        public boolean isHovered(){return hovered;}
        public boolean isInBoundingBox(double a,double b){return a>=x&&a<x+width&&b>=y&&b<y+height;}
        public boolean canFocus(FocusSource source){return false;}
        public boolean onMouseDown(MouseButtonEvent e,boolean twice){return false;}
        public boolean onMouseUp(MouseButtonEvent e){return false;}
        public boolean onMouseDrag(MouseButtonEvent e,double dx,double dy){return false;}
        public boolean onMouseScroll(double a,double b,double delta){return false;}
        public boolean onKeyPress(KeyEvent e){return false;}
        protected int determineHorizontalContentSize(Sizing s){return 0;}
        protected int determineVerticalContentSize(Sizing s){return 0;}
        public void inflate(Size size){
            width=sx.resolve(size.width-margin.dx(),()->determineHorizontalContentSize(sx));
            height=sy.resolve(size.height-margin.dy(),()->determineVerticalContentSize(sy));
        }
        void place(int a,int b){x=a;y=b;}
        public void draw(GuiGraphicsExtractor g,int mx,int my,float partial,float delta){}
        void paint(GuiGraphicsExtractor g,int mx,int my,float delta){
            hovered=isInBoundingBox(mx,my)&&g.containsPointInScissor(mx,my);
            draw(g,mx,my,delta,delta);
            if(hovered&&hint!=null)g.setTooltipForNextFrame(Minecraft.getInstance().font,hint,mx,my);
        }
        Element hit(double a,double b){return isInBoundingBox(a,b)?this:null;}
    }
    public static class Flow extends Element {
        public enum Algorithm { VERTICAL,HORIZONTAL }
        protected final List<Element> nodes=new ArrayList<>();
        private final boolean row;
        protected Insets pad=Insets.of(0);
        protected int gap,scroll;
        protected Surface surface=Surface.BLANK;
        protected HorizontalAlignment ha=HorizontalAlignment.LEFT;
        protected VerticalAlignment va=VerticalAlignment.TOP;
        public Flow(Sizing x,Sizing y,Algorithm algorithm){sizing(x,y);row=algorithm==Algorithm.HORIZONTAL;}
        public Element childAt(int x,int y){return hit(x,y);}
        public void forEachDescendant(Consumer<Element> fn){
            for(var n:children()){fn.accept(n);if(n instanceof Flow f)f.forEachDescendant(fn);}
        }
        public Size fullSize(){return new Size(width+margin.dx(),height+margin.dy());}
        public Flow child(Element n){return child(nodes.size(),n);}
        public Flow child(int i,Element n){
            if(n.parent!=null)n.remove();
            nodes.add(Math.min(i,nodes.size()),n);n.parent=this;return this;
        }
        public List<Element> children(){return List.copyOf(nodes);}
        public Flow clearChildren(){for(var n:nodes)n.parent=null;nodes.clear();return this;}
        public Flow removeChild(Element n){if(nodes.remove(n))n.parent=null;return this;}
        public Flow gap(int g){gap=g;return this;}
        public Flow padding(Insets v){pad=v;return this;}
        public Flow surface(Surface s){surface=s;return this;}
        public Flow horizontalAlignment(HorizontalAlignment a){ha=a;return this;}
        public Flow verticalAlignment(VerticalAlignment a){va=a;return this;}
        public Flow margins(Insets m){margin=m;return this;}
        public Flow positioning(Positioning p){pos=p;return this;}
        int main(Element n){return row?n.width+n.margin.dx():n.height+n.margin.dy();}
        private int total,cross;
        @Override public void inflate(Size available){
            super.inflate(available);
            int w=(sx.mode==2?available.width-margin.dx():width)-pad.dx();
            int h=(sy.mode==2?available.height-margin.dy():height)-pad.dy();
            int flex=0,count=0;
            total=cross=0;
            for(Element n:nodes){
                if(n.pos!=null)continue;
                if(count++>0)total+=gap;
                if((row?n.sx:n.sy).mode==3){flex++;continue;}
                n.inflate(new Size(w,h));total+=main(n);
                cross=Math.max(cross,row?n.height+n.margin.dy():n.width+n.margin.dx());
            }
            if(flex>0){
                int share=Math.max(0,((row?w:h)-total)/flex);
                for(Element n:nodes)if(n.pos==null&&(row?n.sx:n.sy).mode==3){
                    n.inflate(new Size(row?share:w,row?h:share));total+=main(n);
                    cross=Math.max(cross,row?n.height+n.margin.dy():n.width+n.margin.dx());
                }
            }
            if(sx.mode==2)width=(row?total:cross)+pad.dx();
            if(sy.mode==2)height=(row?cross:total)+pad.dy();
            for(Element n:nodes)if(n.pos!=null)n.inflate(new Size(width-pad.dx(),height-pad.dy()));
        }
        @Override void place(int a,int b){
            super.place(a,b);
            int w=width-pad.dx(),h=height-pad.dy();
            int offset=((row?w:h)-total)*(row?ha.ordinal():va.ordinal())/2;
            for(Element n:nodes){
                int dx=row?offset:(w-n.width-n.margin.dx())*ha.ordinal()/2;
                int dy=row?(h-n.height-n.margin.dy())*va.ordinal()/2:offset;
                if(n.pos!=null){
                    dx=n.pos.relative?(w-n.width-n.margin.dx())*n.pos.x/100:n.pos.x;
                    dy=n.pos.relative?(h-n.height-n.margin.dy())*n.pos.y/100:n.pos.y;
                }else offset+=main(n)+gap;
                n.place(x+pad.left+dx+n.margin.left,y+pad.top+dy+n.margin.top-scroll);
            }
        }
        @Override public void draw(GuiGraphicsExtractor g,int mx,int my,float p,float d){
            surface.draw(g,this);
            for(Element n:children())n.paint(g,mx,my,d);
        }
        @Override Element hit(double a,double b){
            if(!isInBoundingBox(a,b))return null;
            for(Element n:nodes.reversed()){var hit=n.hit(a,b);if(hit!=null)return hit;}
            return this;
        }
    }
    public static class ScrollPane<T extends Element> extends Flow {
        public enum ScrollDirection { VERTICAL }
        protected final T body;
        protected int barColor=0xffaaaaaa,barWidth=3;
        private boolean dragging;
        public ScrollPane(ScrollDirection direction,Sizing x,Sizing y,T content){
            super(x,y,Algorithm.VERTICAL);body=content;child(content);
        }
        public T child(){return body;}
        private int max(){return Math.max(0,body.height-height);}
        public void scrollTo(Element n){scroll=Math.clamp(scroll+n.y-y-(height-n.height)/2,0,max());}
        public void scrollTo(double fraction){scroll=(int)(max()*Math.clamp(fraction,0,1));}
        public boolean onMouseScroll(double a,double b,double delta){
            int old=scroll;scroll=Math.clamp(scroll-Math.round(18*delta),0,max());return old!=scroll;
        }
        public boolean onMouseDown(MouseButtonEvent e,boolean twice){
            if(e.x()<width-barWidth-2||max()==0)return false;
            dragging=true;scrollTo(e.y()/height);return true;
        }
        public boolean onMouseDrag(MouseButtonEvent e,double dx,double dy){
            if(dragging)scrollTo(e.y()/height);return dragging;
        }
        public boolean onMouseUp(MouseButtonEvent e){boolean was=dragging;dragging=false;return was;}
        @Override void place(int x,int y){scroll=Math.min(scroll,max());super.place(x,y);}
        @Override public void draw(GuiGraphicsExtractor g,int mx,int my,float p,float d){
            g.enableScissor(x,y,x+width,y+height);
            try{super.draw(g,mx,my,p,d);}finally{g.disableScissor();}
            if(max()>0){
                int thumb=Math.max(5,height*height/body.height),top=y+(height-thumb)*scroll/max();
                g.fill(x+width-barWidth,top,x+width,top+thumb,barColor);
            }
        }
    }
    public static class Overlay<T extends Element> extends Flow {
        boolean dismiss=true;
        Overlay(T content){
            super(Sizing.fill(100),Sizing.fill(100),Algorithm.VERTICAL);
            positioning(Positioning.absolute(0,0));horizontalAlignment(HorizontalAlignment.CENTER);
            verticalAlignment(VerticalAlignment.CENTER);child(content);surface(Surface.VANILLA_TRANSLUCENT);
        }
        public Overlay<T> closeOnClick(boolean value){dismiss=value;return this;}
        public boolean onMouseDown(MouseButtonEvent e,boolean twice){
            Element layer=nodes.getFirst();
            if(dismiss&&(layer.hit(e.x()+x,e.y()+y)==null ||
                layer.width==width&&layer.height==height&&layer.hit(e.x()+x,e.y()+y)==layer))remove();
            return true;
        }
    }

    public static class Caption extends Element {
        protected Component text;
        private Color ink=Color.ofArgb(-1);
        private boolean shadow;
        private HorizontalAlignment alignment=HorizontalAlignment.LEFT;
        private int wrap=Integer.MAX_VALUE;
        public Caption maxWidth(int w){wrap=w;return this;}
        public Caption(Component t){text=t;}
        public Caption text(Component t){text=t;return this;}
        public Component text(){return text;}
        public Caption color(Color c){ink=c;return this;}
        public Caption shadow(boolean enabled){shadow=enabled;return this;}
        public Caption horizontalTextAlignment(HorizontalAlignment a){alignment=a;return this;}
        protected int determineHorizontalContentSize(Sizing s){return Math.min(wrap,Minecraft.getInstance().font.width(text));}
        protected int determineVerticalContentSize(Sizing s){
            var font=Minecraft.getInstance().font;
            return font.wordWrapHeight(text,Math.max(1,width));
        }
        public void draw(GuiGraphicsExtractor g,int mx,int my,float p,float d){
            var font=Minecraft.getInstance().font;
            int top=y;
            for(var line:font.split(text,Math.max(1,width))){
                g.text(font,line,x+(width-font.width(line))*alignment.ordinal()/2,top,ink.argb,shadow);
                top+=font.lineHeight;
            }
        }
    }
    public static class Action extends Element {
        protected Component message;
        public boolean active=true;
        private Consumer<Action> handler;
        public Action(Component c,Consumer<Action> fn){message=c;handler=fn;sy=Sizing.fixed(20);cursorStyle(CursorStyle.HAND);}
        public Component getMessage(){return message;}
        public void setMessage(Component c){message=c;}
        public Action active(boolean a){active=a;return this;}
        public Action onPress(Consumer<Action> fn){handler=fn;return this;}
        public boolean canFocus(FocusSource source){return active;}
        protected int determineHorizontalContentSize(Sizing s){return Minecraft.getInstance().font.width(message)+12;}
        public void onPress(){if(active)handler.accept(this);}
        public boolean onMouseDown(MouseButtonEvent e,boolean twice){if(e.button()!=InputConstants.MOUSE_BUTTON_LEFT||!active)return false;onPress();return true;}
        public boolean onKeyPress(KeyEvent e){if(!e.isSelection())return false;onPress();return true;}
        public void renderContents(GuiGraphicsExtractor g,int mx,int my,float delta){
            g.centeredText(Minecraft.getInstance().font,message,x+width/2,y+(height-9)/2,-1);
        }
        public void draw(GuiGraphicsExtractor g,int mx,int my,float p,float d){renderContents(g,mx,my,d);}
    }
    /** Discrete numeric range. Commit once on release or after a keyboard/wheel change. */
    public abstract static class Range extends Element {
        protected final double min,max,step;
        protected double value;
        protected final Function<Double,Component> format;
        private final Consumer<Double> change;
        private final Runnable commit;
        private final int track;
        private boolean dragging;

        protected Range(double min,double max,double step,double initial,int track,
                        Function<Double,Component> format,Consumer<Double> change,Runnable commit){
            if(!(max>min)||!(step>0)||track<=0)throw new IllegalArgumentException("Invalid range");
            this.min=min;this.max=max;this.step=step;this.track=track;
            this.format=format;this.change=change;this.commit=commit;
            value=snap(initial);cursorStyle(CursorStyle.HORIZONTAL_RESIZE);
        }
        public double value(){return value;}
        private double snap(double raw){return Math.clamp(min+Math.round((raw-min)/step)*step,min,max);}
        private void update(double raw,boolean finish){
            double next=snap(raw);
            if(next==value)return;
            value=next;change.accept(next);
            if(finish)commit.run();
        }
        private void pointer(double x){update(min+Math.clamp(x/track,0,1)*(max-min),false);}
        public boolean canFocus(FocusSource source){return true;}
        public boolean onMouseDown(MouseButtonEvent e,boolean twice){
            if(e.button()!=InputConstants.MOUSE_BUTTON_LEFT)return false;
            dragging=true;pointer(e.x());return true;
        }
        public boolean onMouseDrag(MouseButtonEvent e,double dx,double dy){
            if(dragging)pointer(e.x());return dragging;
        }
        public boolean onMouseUp(MouseButtonEvent e){
            if(!dragging)return false;
            dragging=false;commit.run();return true;
        }
        public boolean onMouseScroll(double x,double y,double amount){
            update(value+step*amount,true);return true;
        }
        public boolean onKeyPress(KeyEvent e){
            if(!e.isLeft()&&!e.isRight())return false;
            update(value+(e.isRight()?step:-step),true);return true;
        }
    }
    public static class Field extends Element {
        public final EditBox editor=new EditBox(Minecraft.getInstance().font,100,16,Component.empty());
        private final List<Consumer<String>> listeners=new ArrayList<>();
        private Predicate<String> filter=s->true;
        private String accepted="";
        private boolean reverting;
        Field(Sizing w){
            sizing(w,Sizing.fixed(10));
            editor.setResponder(s->{
                if(reverting)return;
                if(!filter.test(s)){
                    reverting=true;
                    try{editor.setValue(accepted);}finally{reverting=false;}
                    return;
                }
                accepted=s;
                listeners.forEach(f->f.accept(s));
            });
        }
        public Field onChanged(){return this;}
        public void subscribe(Consumer<String> listener){listeners.add(listener);}
        public void setValue(String s){editor.setValue(s);}
        public String getValue(){return editor.getValue();}
        public void setBordered(boolean b){editor.setBordered(b);}
        public void setTextColor(int c){editor.setTextColor(c);}
        public void setHint(Component hint){editor.setHint(hint);}
        public void setCentered(boolean centered){editor.setCentered(centered);}
        public void setTextShadow(boolean b){editor.setTextShadow(b);}
        public void setMaxLength(int length){editor.setMaxLength(length);}
        public void setFilter(Predicate<String> test){filter=test;}
        public boolean canFocus(FocusSource s){return true;}
        @Override void place(int x,int y){
            super.place(x,y);editor.setX(x);editor.setY(y);editor.setWidth(width);editor.setHeight(height);
        }
        public void draw(GuiGraphicsExtractor g,int mx,int my,float p,float d){editor.extractWidgetRenderState(g,mx,my,d);}
        public boolean onMouseDown(MouseButtonEvent e,boolean twice){editor.onClick(global(e),twice);return true;}
        private MouseButtonEvent global(MouseButtonEvent e){return new MouseButtonEvent(e.x()+x,e.y()+y,e.buttonInfo());}
        public boolean onMouseDrag(MouseButtonEvent e,double dx,double dy){return editor.mouseDragged(global(e),dx,dy);}
        public boolean onKeyPress(KeyEvent e){return editor.keyPressed(e);}
    }
    public static final class NinePatchTexture {
        private record Patch(net.minecraft.resources.Identifier texture,int w,int h,int u,int v,int edge,int center){}
        private static final java.util.Map<net.minecraft.resources.Identifier,Patch> cache=new java.util.HashMap<>();
        private static Patch read(net.minecraft.resources.Identifier id){
            try(var reader=Minecraft.getInstance().getResourceManager().openAsReader(id.withPath("nine_patch_textures/"+id.getPath()+".json"))){
                var json=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                int e=json.getAsJsonObject(json.has("patch_size")?"patch_size":"corner_patch_size").get("width").getAsInt();
                return new Patch(net.minecraft.resources.Identifier.parse(json.get("texture").getAsString()),
                    json.get("texture_width").getAsInt(),json.get("texture_height").getAsInt(),
                    json.has("u")?json.get("u").getAsInt():0,json.has("v")?json.get("v").getAsInt():0,
                    e,json.has("center_patch_size")?json.getAsJsonObject("center_patch_size").get("width").getAsInt():e);
            }catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}
        }
        public static void draw(net.minecraft.resources.Identifier id,GuiGraphicsExtractor g,Element n){
            draw(id,g,n.x,n.y,n.width,n.height);
        }
        public static void draw(net.minecraft.resources.Identifier id,GuiGraphicsExtractor g,int x,int y,int w,int h){
            Patch p=cache.computeIfAbsent(id,NinePatchTexture::read);
            int k=Math.min(p.edge,Math.min(w,h)/2);
            int[] dx={x,x+k,x+w-k,x+w},dy={y,y+k,y+h-k,y+h};
            int[] src={0,p.edge,p.edge+p.center,2*p.edge+p.center};
            for(int i=0;i<3;i++)for(int j=0;j<3;j++)
                if(dx[i]<dx[i+1]&&dy[j]<dy[j+1])g.blit(p.texture,dx[i],dy[j],dx[i+1],dy[j+1],
                    (p.u+src[i])/(float)p.w,(p.u+src[i+1])/(float)p.w,(p.v+src[j])/(float)p.h,(p.v+src[j+1])/(float)p.h);
        }
    }
    public static class Space extends Element { public Space(){sx=Sizing.expand();} }
    public static Flow verticalFlow(Sizing w,Sizing h){return new Flow(w,h,Flow.Algorithm.VERTICAL);}
    public static Flow horizontalFlow(Sizing w,Sizing h){return new Flow(w,h,Flow.Algorithm.HORIZONTAL);}
    public static Overlay<Element> overlay(Element n){return new Overlay<>(n);}
    public static Caption label(Component t){return new Caption(t);}
    public static Field textBox(Sizing w){return new Field(w);}
    public static Space spacer(){return new Space();}
    public abstract static class PanelScreen extends Screen {
        protected Flow root;
        public Flow tree(){return root;}
        protected Element focus,capture;
        protected PanelScreen(Component title){super(title);}
        protected abstract void build(Flow root);
        protected void init(){
            super.init();select(null);capture=null;
            root=verticalFlow(Sizing.fill(100),Sizing.fill(100));build(root);layout();
        }
        private void layout(){root.inflate(new Size(width,height));root.place(0,0);}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float d){
            super.extractRenderState(g,mx,my,d);layout();root.paint(g,mx,my,d);
        }
        private void select(Element next){
            if(focus!=null)focus.focused=false;
            if(focus instanceof Field f)f.editor.setFocused(false);
            focus=next;
            if(next!=null)next.focused=true;
            if(next instanceof Field f)f.editor.setFocused(true);
        }
        private MouseButtonEvent local(Element n,MouseButtonEvent e){
            return new MouseButtonEvent(e.x()-n.x,e.y()-n.y,e.buttonInfo());
        }
        public boolean mouseClicked(MouseButtonEvent e,boolean twice){
            layout();capture=null;
            Element target=root.hit(e.x(),e.y());
            select(target!=null&&target.canFocus(Element.FocusSource.MOUSE_CLICK)?target:null);
            for(Element n=target;n!=null;n=n.parent){
                if(n.onMouseDown(local(n,e),twice)){capture=n;return true;}
            }
            return false;
        }
        public boolean mouseReleased(MouseButtonEvent e){
            Element n=capture;capture=null;return n!=null&&n.onMouseUp(local(n,e));
        }
        public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
            return capture!=null&&capture.onMouseDrag(local(capture,e),dx,dy);
        }
        public boolean mouseScrolled(double x,double y,double dx,double dy){
            for(Element n=root.hit(x,y);n!=null;n=n.parent)
                if(n.onMouseScroll(x-n.x,y-n.y,dy))return true;
            return false;
        }
        public boolean charTyped(CharacterEvent e){return focus instanceof Field f&&f.editor.charTyped(e);}
        private void collect(Element n,List<Element> targets){
            if(n.canFocus(Element.FocusSource.KEYBOARD_CYCLE))targets.add(n);
            if(n instanceof Flow group)for(Element child:group.nodes)collect(child,targets);
        }
        public boolean keyPressed(KeyEvent e){
            Element scope=root;
            for(Element n:root.nodes)if(n instanceof Overlay<?>)scope=n;
            if(e.isEscape()&&scope!=root){scope.remove();select(null);return true;}
            if(e.isCycleFocus()){
                var targets=new ArrayList<Element>();collect(scope,targets);
                if(!targets.isEmpty()){
                    boolean back=e.hasShiftDown();
                    int i=back&&focus==null?0:targets.indexOf(focus);
                    select(targets.get(Math.floorMod(i+(back?-1:1),targets.size())));return true;
                }
            }
            return focus!=null&&focus.onKeyPress(e)||super.keyPressed(e);
        }
        public void removed(){select(null);capture=null;super.removed();}
    }
}
