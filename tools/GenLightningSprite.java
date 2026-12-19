import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * 生成手绘闪电图标 (16x16 PNG,带描边)。
 * 用法: java GenLightningSprite <输出png路径>
 */
public class GenLightningSprite {
    public static void main(String[] args) throws Exception {
        int size = 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Polygon bolt = new Polygon(
                new int[] {10, 4, 8, 6, 12, 8},
                new int[] {0, 9, 9, 15, 6, 6},
                6
        );
        // 深色描边
        g.setColor(new Color(0x6B5427));
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(bolt);
        // 金色填充
        g.setColor(new Color(0xFFD84D));
        g.fill(bolt);
        g.dispose();
        File out = new File(args[0]);
        out.getParentFile().mkdirs();
        ImageIO.write(img, "png", out);
        System.out.println("written " + out.getAbsolutePath());
    }
}
