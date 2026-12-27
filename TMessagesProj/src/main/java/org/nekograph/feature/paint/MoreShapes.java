package org.nekograph.feature.paint;

import static org.telegram.messenger.LocaleController.getString;

import org.telegram.messenger.R;
import org.telegram.ui.Components.Paint.Brush;
import org.telegram.ui.Components.Paint.Shape;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Line, curve and oval behind the official shapes of the painting. */
public final class MoreShapes {

    private static final int LINE = 5, CURVE = 6, OVAL = 7;

    /** Goes into the official shader, behind the arrow: how far a point is from the outline. */
    public static final String SHADER =
            "   } else if (type == 5 || type == 6) {" +
            "       p += center;" +
            "       vec2 b = center - middle * 2. + radius;" +
            "       if (dot(b, b) < 4.) {" + // straight, where the way of the curve divides by zero
            "           vec2 way = radius - center, from = p - center;" +
            "           sdf = length(from - way * clamp(dot(from, way) / max(dot(way, way), 1.), 0., 1.));" +
            "       } else {" +
            "           sdf = sdBezier(center, middle, radius, p);" +
            "       }" +
            "   } else if (type == 7) {" +
            "       vec2 r = max(abs(radius), 1.), q = p / r;" +
            "       float k = length(q), g = length(q / r);" +
            "       sdf = g > 0. ? k * (k - 1.) / g : -min(r.x, r.y);";

    private MoreShapes() {
    }

    /** The official list with ours; the number of a shape is its place there. */
    public static List<Brush.Shape> behind(Brush.Shape... official) {
        final List<Brush.Shape> all = new ArrayList<>(Arrays.asList(official));
        all.add(new Added(LINE, R.string.NekoPaintLine, R.drawable.neko_shape_line, R.drawable.neko_shape_line));
        all.add(new Added(CURVE, R.string.NekoPaintCurve, R.drawable.neko_shape_curve, R.drawable.neko_shape_curve));
        all.add(new Added(OVAL, R.string.NekoPaintOval, R.drawable.neko_shape_oval, R.drawable.neko_shape_oval_fill));
        return all;
    }

    /** The official shape whose points and places it has. */
    public static int like(int type) {
        return type == OVAL ? Brush.Shape.SHAPE_TYPE_RECTANGLE : type == LINE || type == CURVE ? Brush.Shape.SHAPE_TYPE_ARROW : type;
    }

    /** How it lies at first: the oval is flat, the curve bent. */
    public static void begin(Shape shape) {
        final int type = shape.brush.getShapeShaderType();
        if (type == OVAL) shape.radiusY *= .65f;
        if (type == CURVE) shape.middleX += shape.arrowTriangleLength;
        follow(shape);
    }

    /** Of the points of an arrow (head, middle, end) only the arrow has the first, and a line needs just its end. */
    public static boolean hasPoint(Shape shape, int place) {
        final int type = shape.brush.getShapeShaderType();
        return type != LINE && type != CURVE || place >= (type == LINE ? 2 : 1);
    }

    /** The middle of a line stays between its ends. */
    public static void follow(Shape shape) {
        if (shape.brush.getShapeShaderType() != LINE) return;
        shape.middleX = (shape.centerX + shape.radiusX) / 2;
        shape.middleY = (shape.centerY + shape.radiusY) / 2;
    }

    private static final class Added extends Brush.Shape {

        private final int type, name, icon, filledIcon;

        Added(int type, int name, int icon, int filledIcon) {
            this.type = type;
            this.name = name;
            this.icon = icon;
            this.filledIcon = filledIcon;
        }

        @Override
        public int getShapeShaderType() {
            return type;
        }

        @Override
        public String getShapeName() {
            return getString(name);
        }

        @Override
        public int getIconRes() {
            return icon;
        }

        @Override
        public int getFilledIconRes() {
            return filledIcon;
        }
    }
}
