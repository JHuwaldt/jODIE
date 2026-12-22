/*
 *  OTISFit -- Reads and stores the OTIS curve fit type of a table's independent variables.
 *
 *  Copyright (C) 2026, Joseph A. Huwaldt. All rights reserved.
 *
 *  This program is free software; you can redistribute it and/or
 *  modify it under the terms of the GNU General Public License
 *  as published by the Free Software Foundation; either version 3
 *  of the License, or (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package jahuwaldt.jodie;

import jahuwaldt.js.tables.Float64Table;
import jahuwaldt.js.tables.OTISTableReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The OTIS curve fit degree and chamfer width of each independent variable of a table,
 * which are stored in the table's meta-data. A table with no curve fit degree is
 * linear, which is also what the OTIS table writer assumes. Keys are matched the same
 * way the writer matches them: by the variable's name, ignoring case.
 *
 * @author Joseph A. Huwaldt
 */
public final class OTISFit {

    /** The curve fit degree used when a table doesn't give one. */
    public static final int DEFAULT_DEGREE = 1;

    /** The chamfer width used when a table doesn't give one. */
    public static final double DEFAULT_CHAMFER_WIDTH = 0.05;

    private OTISFit() { }

    /**
     * @return The OTIS curve fit degree (0, 1, 3, 5 or 6) of the specified independent.
     */
    public static int getDegree(Float64Table table, int dim) {
        Object value = find(table, OTISTableReader.CURVEFITDEGREE_KEY, dim);
        return value instanceof Number ? ((Number)value).intValue() : DEFAULT_DEGREE;
    }

    /**
     * @return The chamfer width of the specified independent.
     */
    public static double getChamferWidth(Float64Table table, int dim) {
        Object value = find(table, OTISTableReader.CHAMFERWIDTH_KEY, dim);
        return value instanceof Number ? ((Number)value).doubleValue() : DEFAULT_CHAMFER_WIDTH;
    }

    /**
     * Store the curve fit degree of an independent. The chamfer width is only kept for
     * a chamfer fit (degree 6).
     */
    public static void set(Float64Table table, int dim, int degree, double chamferWidth) {
        remove(table, OTISTableReader.CURVEFITDEGREE_KEY, dim);
        remove(table, OTISTableReader.CHAMFERWIDTH_KEY, dim);
        String name = table.getIndepName(dim).toString();
        table.putMetaData(OTISTableReader.CURVEFITDEGREE_KEY + "_" + name, degree);
        if (degree == 6)
            table.putMetaData(OTISTableReader.CHAMFERWIDTH_KEY + "_" + name, chamferWidth);
    }

    //  All the meta-data keys that refer to the specified independent, best match first.
    private static List<Object> keys(Float64Table table, String prefix, int dim) {
        CharSequence name = table.getIndepName(dim);
        String raw = prefix + "_" + name;
        String clean = prefix + "_" + OTISTableReader.sanitizeIndepName(name);
        List<Object> keys = new ArrayList<>();
        for (Map.Entry<Object, Object> entry : table.getAllMetaData().entrySet()) {
            String key = String.valueOf(entry.getKey());
            if (key.equals(raw))
                keys.add(0, entry.getKey());
            else if (key.equalsIgnoreCase(raw) || key.equalsIgnoreCase(clean))
                keys.add(entry.getKey());
        }
        return keys;
    }

    private static Object find(Float64Table table, String prefix, int dim) {
        List<Object> keys = keys(table, prefix, dim);
        return keys.isEmpty() ? null : table.getMetaData(keys.get(0));
    }

    private static void remove(Float64Table table, String prefix, int dim) {
        for (Object key : keys(table, prefix, dim))
            table.removeMetaData(key);
    }
}
