/*
 *   TRUtils -- A collection of utility methods for FTableReader object use.
 *
 *   Copyright (C) 2004-2016, by Joseph A. Huwaldt.
 *   All rights reserved.
 *
 *   This library is free software; you can redistribute it and/or
 *   modify it under the terms of the GNU Lesser General Public
 *   License as published by the Free Software Foundation; either
 *   version 3 of the License, or (at your option) any later version.
 *   
 *   This library is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 *   Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public License
 *   along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package jahuwaldt.js.tables;

import java.io.IOException;
import java.io.StreamTokenizer;
import static java.io.StreamTokenizer.TT_EOF;
import static java.io.StreamTokenizer.TT_EOL;
import static java.io.StreamTokenizer.TT_NUMBER;
import static java.io.StreamTokenizer.TT_WORD;
import java.text.MessageFormat;
import static java.text.MessageFormat.format;
import static java.util.Objects.requireNonNull;
import java.util.ResourceBundle;

/**
 * A collection of static methods that are useful for TableReader objects to use.
 * 
 * <p> Modified by: Joseph A. Huwaldt </p>
 * 
 * @author Joseph A. Huwaldt, Date: June 13, 2004
 * @version September 1, 2016
 */
public class TRUtils {

    private static final ResourceBundle RESOURCES = Float64Table.RESOURCES;

    /**
     * Skips to the start of the next line of the supplied input stream. (Reads tokens
     * until EOL is encountered). WARNING: The tokenizer MUST be set to recognize EOLs as
     * tokens for this to work! e.g.: tokenizer.eolIsSignificant( true );
     *
     * @param tokenizer A tokenizer for the input file stream.
     * @throws java.io.IOException
     */
    public static void nextLine(StreamTokenizer tokenizer) throws IOException {
        requireNonNull(tokenizer, MessageFormat.format(RESOURCES.getString("paramNullErr"), "tokenizer"));
        int tokentype;
        while ((tokentype = tokenizer.nextToken()) != TT_EOF) {
            if (tokentype == TT_EOL)
                break;
        }
    }

    /**
     * Read in the next numeric value from a stream tokenizer. This routine includes the
     * ability to read exponential numbers from the stream tokenizer.
     *
     * @param tokenizer A tokenizer for the input file stream.
     * @return Returns next numeric value read from the tokenizer.
     * @throws java.io.IOException
     */
    public static double nextNumber(StreamTokenizer tokenizer) throws IOException {
        requireNonNull(tokenizer, MessageFormat.format(RESOURCES.getString("paramNullErr"), "tokenizer"));
        
        // Read in a number.
        int tokentype = tokenizer.nextToken();
        if (tokentype == TT_EOF)
            throw new IOException(format(RESOURCES.getString("EOFErrMsg"), tokenizer.lineno()));

        else {
            if (tokentype != TT_NUMBER)
                throw new IOException(format(RESOURCES.getString("expNumberErrMsg"), tokenizer.lineno()));
        }

        double value = tokenizer.nval;
        int numberLine = tokenizer.lineno();

        // Check to see if this is an exponential number.  An exponent must be on the same
        // line as the number it belongs to.  A word on a later line (such as a table named
        // "e" or "e1") is the start of the next item, not an exponent.
        tokentype = tokenizer.nextToken();
        if (tokentype == TT_WORD && tokenizer.lineno() == numberLine) {
            String word = tokenizer.sval;
            if (word.matches("[eE][+-]?\\d+")) {
                // We have an exponent, build up the number.
                value = applyExponent(value, Integer.parseInt(word.substring(1)));

            } else if (word.equals("e") || word.equals("E")) {
                // The tokenizer may treat "+" as white space ("1.5E+3" is then "1.5", "E", "3").
                int next = tokenizer.nextToken();
                if (next == TT_NUMBER && tokenizer.lineno() == numberLine && tokenizer.nval == Math.rint(tokenizer.nval))
                    value = applyExponent(value, (int)tokenizer.nval);
                else {
                    throw new IOException(format(RESOURCES.getString("expExponentErrMsg"), tokenizer.lineno()));
                }

            } else
                // It's not an E so it isn't an exponential number.
                tokenizer.pushBack();

        } else
            // It's not a word on the same line, so it isn't an exponential number.
            tokenizer.pushBack();

        // Return the final number.
        return value;
    }

    /**
     * Multiplies a value by a power of ten. Negative exponents divide by an exactly
     * representable power of ten to avoid needless round-off.
     */
    private static double applyExponent(double value, int exp) {
        if (exp < 0)
            return value / Math.pow(10., -exp);
        return value * Math.pow(10., exp);
    }

    /**
     * Read in the next string value from a stream tokenizer.
     *
     * @param tokenizer A tokenizer for the input file stream.
     * @return Returns next string value read from the tokenizer.
     * @throws java.io.IOException
     */
    public static String nextWord(StreamTokenizer tokenizer) throws IOException {
        requireNonNull(tokenizer, MessageFormat.format(RESOURCES.getString("paramNullErr"), "tokenizer"));
        
        int tokentype = tokenizer.nextToken();
        if (tokentype == TT_EOF)
            throw new IOException(format(RESOURCES.getString("EOFErrMsg"), tokenizer.lineno()));

        else {
            if (tokentype != TT_WORD)
                throw new IOException(format(RESOURCES.getString("expWordErrMsg"), tokenizer.lineno()));
        }

        return tokenizer.sval;
    }

    /**
     * Method that adds spaces to the start of the formatted number (or any other string
     * actually) until the string reaches the specified length.
     *
     * @param size  The overall length of the resulting string. Spaces will be added to
     *              the input string until it reaches this length.
     * @param input The input string buffer to have the spaces added onto.
     * @return The input string buffer is modified, but a reference to it is also
     *         returned.
     */
    public static StringBuffer addSpaces(int size, StringBuffer input) {
        requireNonNull(input, MessageFormat.format(RESOURCES.getString("paramNullErr"), "input"));
        
        int length = input.length();
        while (length < size) {
            input.insert(0, " ");
            length += 1;
        }
        return input;
    }

    /**
     * Replace any characters in a table or variable name that the file format can't
     * hold with an underscore.
     *
     * @param name    The name to be cleaned.
     * @param illegal The characters that can not be used in the name.
     * @return The name with each illegal character replaced by "_".
     */
    public static String replaceIllegalChars(CharSequence name, String illegal) {
        requireNonNull(name, MessageFormat.format(RESOURCES.getString("paramNullErr"), "name"));

        StringBuilder buf = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); ++i) {
            char c = name.charAt(i);
            buf.append(illegal.indexOf(c) >= 0 ? '_' : c);
        }
        return buf.toString();
    }

}
