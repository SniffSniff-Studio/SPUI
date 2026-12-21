package studio.sniffsniff.spui;

import java.util.*;
import java.util.function.*;

/** Screen-local component tree. Coordinates are logical GUI pixels. */
public final class Ui {
    public record Theme(int background, int panel, int control, int accent, int ink, int radius,
                        int border, int hover, int pressed, int padding, int sliderThumb) {
        public Theme {
            if (radius < 0 || padding < 0 || sliderThumb < 1)
                throw new IllegalArgumentException("Invalid control dimensions");
        }

        public Theme(int background, int panel, int control, int accent, int ink, int radius) {
            this(background, panel, control, accent, ink, radius, control,
                    mix(control, accent, .22), mix(control, accent, .45), 4, 10);
        }

        public static Builder builder() { return DARK.toBuilder(); }
        public Builder toBuilder() { return new Builder(this); }

        public static final class Builder {
            private int background, panel, control, accent, ink, radius;
            private int border, hover, pressed, padding, sliderThumb;

            private Builder(Theme base) {
                background = base.background;
                panel = base.panel;
                control = base.control;
                accent = base.accent;
                ink = base.ink;
                radius = base.radius;
                border = base.border;
                hover = base.hover;
                pressed = base.pressed;
                padding = base.padding;
                sliderThumb = base.sliderThumb;
            }

            public Builder background(int value) { background = value; return this; }
            public Builder panel(int value) { panel = value; return this; }
            public Builder control(int value) { control = value; return this; }
            public Builder accent(int value) { accent = value; return this; }
            public Builder foreground(int value) { ink = value; return this; }
            public Builder radius(int value) { radius = value; return this; }
            public Builder border(int value) { border = value; return this; }
            public Builder hover(int value) { hover = value; return this; }
            public Builder pressed(int value) { pressed = value; return this; }
            public Builder padding(int value) { padding = value; return this; }
            public Builder sliderThumb(int value) { sliderThumb = value; return this; }

            public Theme build() {
                return new Theme(background, panel, control, accent, ink, radius,
                        border, hover, pressed, padding, sliderThumb);
            }
        }

        public static final Theme DARK = new Theme(0xff101521,0xff1d2535,0xff344159,0xff54d9ba,0xfff4f7ff,5);
        public static final Theme LIGHT = new Theme(0xffe6eef7,0xffffffff,0xffdae4ef,0xff087465,0xff162236,5);
    }
    public interface Canvas {
        void box(int x,int y,int w,int h,int radius,int top,int bottom);
        void text(String s,int x,int y,int color);
        int width(String s);
        void image(String id,int x,int y,int w,int h);
        void clip(int x,int y,int w,int h);
        void pop();
    }
    public static int mix(int a,int b,double t) {
        int result=0;
        for(int i=0;i<32;i+=8)
            result |= (int)Math.round(((a>>>i)&255)*(1-t)+((b>>>i)&255)*t)<<i;
        return result;
    }
    public static class Node {
        public int x,y,w,h;
        public int width, height=22, margin;
        public boolean focusable, hovered, focused, pressed;
        public double hover;
        public Theme style;
        Ui owner;
        protected final Theme theme() {
            for (Node node = this; node != null; node = node.parent) {
                if (node.style != null) return node.style;
                if (node.owner != null) return node.owner.theme;
            }
            return Theme.DARK;
        }
        private Group parent;
        public final Group parentNode() { return parent; }
        public Node size(int width,int height) { this.width=width; this.height=height; return this; }
        public Node margin(int m) { margin=Math.max(0,m); return this; }
        public Node style(Theme t) { style=t; return this; }
        public int measure(int availableWidth) { return Math.max(0,height); }
        public boolean contains(double a,double b) { return a>=x && b>=y && a<x+w && b<y+h; }
        void place(int a,int b,int c,int d) {
            x=a; y=b; w=Math.max(0,c); h=Math.max(0,d);
        }
        public void paint(Canvas g,Theme t) {}
        public void down(double x,double y) {}
        public void drag(double x,double y) {}
        public void up(boolean inside) {}
        public boolean key(int key) { return false; }
        public boolean type(int cp) { return false; }
        protected void surface(Canvas g,Theme t) {
            int edge = focused ? t.accent : t.border;
            int i = focused || t.border != t.control ? 1 : 0;
            if (i > 0) g.box(x,y,w,h,t.radius,edge,edge);
            int color = pressed ? t.pressed : mix(t.control,t.hover,hover);
            g.box(x+i,y+i,w-i*2,h-i*2,t.radius,color,color);
        }
    }
    public enum Layout { COLUMN, ROW, GRID, FLOW, OVERLAY }
    public enum Align { START, CENTER, END }
    public static class Group extends Node {
        private final List<Node> children=new ArrayList<>();
        private final Layout layout;
        private int columns=1, pad, gap=4;
        protected int gutter() { return 0; }
        public int offset() { return 0; }
        protected void updateViewport() {}
        protected final int contentHeight() { return arrange(w,false) + 2*pad; }
        private Align align=Align.START;
        public Group(Layout layout,Node... nodes) {
            this.layout=layout; height=0;
            for(Node n:nodes) add(n);
        }
        public Group add(Node n) {
            for(Node p=this;p!=null;p=p.parent) if(p==n) throw new IllegalArgumentException("Cycle");
            if(n.parent!=null || n.owner!=null) throw new IllegalArgumentException("Already attached");
            n.parent=this; children.add(n); return this;
        }
        public Group spacing(int pad,int gap) { this.pad=Math.max(0,pad); this.gap=Math.max(0,gap); return this; }
        public Group align(Align a) { align=a; return this; }
        public Group add(Node... nodes) {
            for (Node node : nodes) add(node);
            return this;
        }
        public Group padding(int pixels) { return spacing(pixels, gap); }
        private int shift(int space) { return Math.max(0,space)*align.ordinal()/2; }
        public int measure(int aw) { return height>0?height:arrange(aw,false)+2*pad; }
        @Override void place(int a,int b,int c,int d) {
            super.place(a,b,c,d);
            updateViewport();
            arrange(w,true);
        }
        private int arrange(int outer,boolean apply) {
            int span=Math.max(0,outer-2*pad-gutter());
            int flex=0, free=span-gap*Math.max(0,children.size()-1);
            if(layout==Layout.ROW) for(Node n:children) {
                if(n.width<=0) flex++;
                else free-=n.width+2*n.margin;
            }
            int left=0, top=0, line=0, index=0;
            for(Node n:children) {
                int m=n.margin;
                int natural=n.width>0?n.width+2*m:span;
                int cell=switch(layout) {
                    case GRID -> (span-gap*(columns-1))/columns;
                    case ROW -> n.width>0?natural:Math.max(0,free/flex);
                    case FLOW -> Math.min(span,natural);
                    default -> span;
                };
                if(index>0 && (layout==Layout.COLUMN || layout==Layout.GRID && index%columns==0
                        || layout==Layout.FLOW && left+cell>span)) {
                    top+=line+gap; line=left=0;
                }
                int cw=Math.max(0,Math.min(natural,cell)-2*m);
                int ch=n.measure(cw);
                if(apply) {
                    int dy=layout==Layout.OVERLAY || layout==Layout.ROW?shift(h-2*pad-ch-2*m):0;
                    n.place(x+pad+left+m+shift(cell-cw-2*m),y+pad+top+m-offset()+dy,cw,ch);
                }
                if(layout!=Layout.OVERLAY) left+=cell+gap;
                line=Math.max(line,ch+2*m); index++;
            }
            return top+line;
        }
    }

    /** Decorates a layout without changing how its children are measured. */
    public static class Panel extends Group {
        public Panel(Node... children) { this(Layout.COLUMN, children); }
        public Panel(Layout layout, Node... children) { super(layout, children); }

        @Override public void paint(Canvas g, Theme t) {
            g.box(x, y, w, h, t.radius, t.border, t.border);
            g.box(x+1, y+1, w-2, h-2, Math.max(0,t.radius-1), t.panel, t.panel);
        }
    }

    /** Vertical viewport. Nest a Panel inside it for scrolling cards. */
    public static class ScrollContainer extends Group {
        private int offset, limit;

        public ScrollContainer(Node... children) { this(Layout.COLUMN, children); }
        public ScrollContainer(Layout layout, Node... children) { super(layout, children); }

        @Override protected int gutter() { return 5; }
        @Override public int offset() { return offset; }
        @Override protected void updateViewport() {
            limit = Math.max(0, contentHeight()-h);
            offset = Math.clamp(offset, 0, limit);
        }

        private boolean move(long amount) {
            int next = Math.clamp(offset + amount, 0, limit);
            if (next == offset) return false;
            offset = next;
            return true;
        }

        @Override public void paint(Canvas g,Theme t) {
            if(limit>0) {
                int thumb=Math.min(h,Math.max(6,(int)((long)h*h/(h+limit))));
                g.box(x+w-4,y+(h-thumb)*offset/limit,3,thumb,1,t.accent,t.accent);
            }
        }
    }
    public static Group column(Node... n) { return new Group(Layout.COLUMN,n); }
    public static Group row(Node... n) { return new Group(Layout.ROW,n); }
    public static Group grid(int columns,Node... n) {
        Group g=new Group(Layout.GRID,n); g.columns=Math.max(1,columns); return g;
    }
    public static Group flow(Node... n) { return new Group(Layout.FLOW,n); }
    public static Group overlay(Node... n) { return new Group(Layout.OVERLAY,n); }

    public static class Label extends Node {
        public String value;
        public Label(String text) { value=text; height=16; }
        public void paint(Canvas g,Theme t) { g.text(value,x,y+(h-9)/2,t.ink); }
    }
    public static class Button extends Label {
        private final Runnable action;
        public Button(String text,Runnable action) {
            super(text); this.action=action; height=22; focusable=true;
        }
        public void paint(Canvas g,Theme t) {
            surface(g,t); g.text(value,x+Math.max(3,(w-g.width(value))/2),y+(h-9)/2,t.ink);
        }
        public void activate() { action.run(); }
        public void up(boolean inside) { if(inside) activate(); }
        public boolean key(int key) {
            if(key!=257 && key!=32) return false;
            activate(); return true;
        }
    }
    public static class Checkbox extends Button {
        public boolean checked;
        private final Consumer<Boolean> change;
        public Checkbox(String text,boolean initial,Consumer<Boolean> change) {
            super(text,()->{}); checked=initial; this.change=change;
        }
        public void activate() { checked=!checked; change.accept(checked); }
        public void paint(Canvas g,Theme t) {
            surface(g,t);
            g.box(x+5,y+h/2-5,10,10,2,t.ink,t.ink);
            int c=checked?t.accent:t.panel;
            g.box(x+6,y+h/2-4,8,8,1,c,c);
            g.text(value,x+20,y+(h-9)/2,t.ink);
        }
    }
    public static class Switch extends Checkbox {
        public Switch(String text,boolean initial,Consumer<Boolean> change) { super(text,initial,change); }
        public void paint(Canvas g,Theme t) {
            surface(g,t);
            int c=checked?t.accent:t.panel;
            g.box(x+4,y+h/2-6,23,12,6,c,c);
            g.box(x+(checked?17:6),y+h/2-4,8,8,4,checked?t.background:t.ink,checked?t.background:t.ink);
            g.text(value,x+31,y+(h-9)/2,t.ink);
        }
    }
    public static class ProgressBar extends Node {
        public double value;
        public ProgressBar(double initial) { value=initial; height=8; }
        public void paint(Canvas g,Theme t) {
            g.box(x,y,w,h,t.radius,t.control,t.control);
            g.box(x,y,(int)(w*Math.clamp(value,0,1)),h,t.radius,t.accent,mix(t.accent,t.panel,.2));
        }
    }
    public static class Slider extends ProgressBar {
        private final DoubleConsumer change;
        public Slider(double initial,DoubleConsumer change) {
            super(Math.clamp(initial,0,1)); this.change=change; height=20; focusable=true;
        }
        private void set(double v) { value=Math.clamp(v,0,1); change.accept(value); }
        public void down(double a,double b) { drag(a,b); }
        private int thumb() { return Math.min(theme().sliderThumb, Math.min(w,h)); }
        public void drag(double a,double b) { set((a-x-thumb()/2.0)/Math.max(1,w-thumb())); }
        public boolean key(int k) {
            if(k!=263 && k!=262) return false;
            set(value+(k==262?.05:-.05)); return true;
        }
        public void paint(Canvas g,Theme t) {
            surface(g,t);
            int thumb = Math.min(t.sliderThumb, Math.min(w,h));
            int pos = (int)(value*(w-thumb));
            g.box(x+thumb/2,y+h/2-2,pos,4,2,t.accent,t.accent);
            g.box(x+pos,y+(h-thumb)/2,thumb,thumb,thumb/2,t.ink,t.ink);
        }
    }
    public static class TextBox extends Node {
        private String text;
        private int cursor;
        private final Consumer<String> change;
        public TextBox(String initial,Consumer<String> change) {
            text=initial; cursor=text.length(); this.change=change; focusable=true;
        }
        public String value() { return text; }
        private void replace(int start,int end,String s) {
            text=text.substring(0,start)+s+text.substring(end);
            cursor=start+s.length(); change.accept(text);
        }
        public boolean type(int cp) {
            if(Character.isISOControl(cp)) return false;
            replace(cursor,cursor,Character.toString(cp)); return true;
        }
        public boolean key(int k) {
            int before=cursor==0?0:text.offsetByCodePoints(cursor,-1);
            int after=cursor==text.length()?cursor:text.offsetByCodePoints(cursor,1);
            switch(k) {
                case 259 -> replace(before,cursor,"");
                case 261 -> replace(cursor,after,"");
                case 263 -> cursor=before;
                case 262 -> cursor=after;
                case 268 -> cursor=0;
                case 269 -> cursor=text.length();
                default -> { return false; }
            }
            return true;
        }
        public void paint(Canvas g,Theme t) {
            surface(g,t);
            int dx=g.width(text.substring(0,cursor)), start=x+t.padding-Math.max(0,dx-w+2*t.padding+1);
            g.text(text,start,y+(h-9)/2,t.ink);
            if(focused) g.box(start+dx,y+h/2-5,1,10,0,t.accent,t.accent);
        }
    }
    public static class Dropdown extends Button {
        private final List<String> options;
        private final IntConsumer change;
        private int index, highlight;
        private boolean open;
        public Dropdown(List<String> items,int initial,IntConsumer change) {
            super(items.get(initial),()->{}); options=List.copyOf(items); index=initial; this.change=change;
        }
        public int index() { return index; }
        public boolean expanded() { return open; }
        public int measure(int aw) { return height*(open?1+options.size():1); }
        public void activate() { open=!open; highlight=index; }
        private void select() {
            index=highlight; value=options.get(index); open=false; change.accept(index);
        }
        public void down(double a,double b) { highlight=(int)(b-y)/height-1; }
        public void up(boolean inside) {
            if(!inside) { highlight=index; return; }
            if(open && highlight>=0 && highlight<options.size()) select(); else activate();
        }
        public boolean key(int k) {
            if(!open) return super.key(k);
            switch(k) {
                case 256 -> open=false;
                case 257,32 -> select();
                case 264,265 -> highlight=Math.floorMod(highlight+(k==264?1:-1),options.size());
                default -> { return false; }
            }
            return true;
        }
        public void paint(Canvas g,Theme t) {
            surface(g,t); g.text(value,x+t.padding+2,y+7,t.ink); g.text(open?"-":"+",x+w-12,y+7,t.ink);
            if(open) for(int i=0;i<options.size();i++)
                g.text(options.get(i),x+10,y+7+(i+1)*height,i==highlight?t.accent:t.ink);
        }
    }
    public static class Image extends Node {
        public String id;
        public Image(String id) { this.id=id; }
        public void paint(Canvas g,Theme t) { g.image(id,x,y,w,h); }
    }
    public static class Spacer extends Node { public Spacer(int pixels) { height=pixels; } }
    public static class Divider extends Spacer {
        public Divider() { super(1); }
        public void paint(Canvas g,Theme t) { g.box(x,y,w,h,0,t.control,t.control); }
    }
    public static class CustomComponent extends Node {
        private final BiConsumer<Canvas,CustomComponent> painter;
        public CustomComponent(BiConsumer<Canvas,CustomComponent> painter) { this.painter=painter; }
        public void paint(Canvas g,Theme t) { painter.accept(g,this); }
    }

    public Theme theme=Theme.DARK;
    public final Group root;
    private Node focus,capture;
    private int width,height;
    public Ui(Group root) { this(root, Theme.DARK); }
    public Ui(Group root, Theme theme) {
        this.root = Objects.requireNonNull(root);
        this.theme = Objects.requireNonNull(theme);
        if (root.parentNode() != null || root.owner != null) throw new IllegalArgumentException("Root already attached");
        root.owner = this;
    }
    public void resize(int w,int h) { width=w; height=h; root.place(0,0,w,h); }
    private Node hit(Node n,double x,double y) {
        if(!n.contains(x,y)) return null;
        if(n instanceof Group group) for(Node child:group.children.reversed()) {
            Node target=hit(child,x,y);
            if(target!=null) return target;
        }
        return n;
    }
    private void focus(Node n) {
        if(focus==n) return;
        if(focus instanceof Dropdown d) d.open=false;
        if(focus!=null) focus.focused=false;
        focus=n;
        if(n!=null) n.focused=true;
    }
    public boolean down(double x,double y) {
        if (capture != null) blur();
        Node n=hit(root,x,y);
        focus(n!=null && n.focusable?n:null);
        capture=focus;
        if(capture==null) return false;
        capture.pressed=true; capture.down(x,y); return true;
    }
    public boolean drag(double x,double y) {
        if(capture==null) return false;
        capture.drag(x,y); return true;
    }
    public boolean up(double x,double y) {
        if(capture==null) return false;
        Node n=capture; capture=null; n.pressed=false;
        n.up(hit(root,x,y)==n); resize(width,height); return true;
    }
    public void blur() {
        focus(null);
        if(capture!=null) capture.pressed=false;
        capture=null;
    }
    public boolean scroll(double x,double y,double delta) {
        for(Node n=hit(root,x,y);n!=null;n=n.parent) if (n instanceof ScrollContainer viewport
                && viewport.move(-Math.round(delta*22))) {
            resize(width,height);
            return true;
        }
        return false;
    }
    private void collect(Node n,List<Node> nodes) {
        if(n.focusable) nodes.add(n);
        if(n instanceof Group g) for(Node child:g.children) collect(child,nodes);
    }
    public boolean key(int key,boolean shift) {
        if(key==258) {
            List<Node> nodes=new ArrayList<>(); collect(root,nodes);
            if(nodes.isEmpty()) return false;
            int i=focus==null && shift?0:nodes.indexOf(focus);
            focus(nodes.get(Math.floorMod(i+(shift?-1:1),nodes.size())));
            resize(width,height);
            for(Node p=focus.parent;p!=null;p=p.parent) if(p instanceof ScrollContainer g) {
                int dy=focus.y<g.y?focus.y-g.y:Math.max(0,focus.y+focus.h-g.y-g.h);
                if (g.move(dy)) resize(width,height);
            }
            return true;
        }
        if(focus==null || !focus.key(key)) return false;
        resize(width,height); return true;
    }
    public boolean type(int cp) { return focus!=null && focus.type(cp); }
    public void render(Canvas g,double mx,double my,double seconds) {
        resize(width,height);
        draw(root,g,theme,hit(root,mx,my),1-Math.exp(-14*Math.max(0,seconds)));
    }
    private void draw(Node n,Canvas g,Theme inherited,Node target,double step) {
        if(n.w<=0 || n.h<=0) return;
        Theme t=n.style==null?inherited:n.style;
        n.hovered=n==target;
        n.hover+=((n.hovered?1:0)-n.hover)*step;
        g.clip(n.x,n.y,n.w,n.h);
        try {
            n.paint(g,t);
            if(n instanceof Group group) for(Node child:group.children)
                if(child.y+child.h>n.y && child.y<n.y+n.h) draw(child,g,t,target,step);
        } finally { g.pop(); }
    }
}
