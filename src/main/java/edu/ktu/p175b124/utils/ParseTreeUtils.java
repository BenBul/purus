package edu.ktu.p175b124.utils;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.antlr.v4.gui.TreeViewer;
import org.antlr.v4.runtime.tree.ParseTree;

import edu.ktu.purus.syntax.PurusParser;

public class ParseTreeUtils {
    public static void saveParseTreeToFile(PurusParser parser, ParseTree tree, String filename) {
        TreeViewer viewer = new TreeViewer(Arrays.asList(parser.getRuleNames()), tree);
        viewer.setScale(1.5);

        Dimension size = viewer.getPreferredSize();

        BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();

        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, size.width, size.height);

        g2.setColor(Color.BLACK);

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        viewer.paint(g2);
        g2.dispose();

        try {
            ImageIO.write(image, "png", new File(filename));
            System.out.println("Parse tree saved to: " + filename);
        } catch (IOException e) {
            System.err.println("Error saving image: " + e.getMessage());
        }
    }
}
