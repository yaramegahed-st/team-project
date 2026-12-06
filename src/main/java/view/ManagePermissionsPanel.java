package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.manage_permissions.ManagePermissionsController;
import interface_adapter.manage_permissions.ManagePermissionsViewModel;
import interface_adapter.settings.SettingsViewModel;
import view.components.DeckAccessHandler;
import view.components.DeckDialogs;
import view.components.LabelHoverZoom;
import view.components.OutlinedLabel;
import view.style.FontLoader;
import view.style.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Lists every deck the signed-in user can reach (including the ones inside folders), with where it
 * is stored, the user's role, and the deck's permission. Reached from Settings > MANAGE
 * PERMISSIONS. The list is reloaded every time the screen is shown.
 */
public class ManagePermissionsPanel extends JPanel {
  private static final double BASE_W = 651.0;
  private static final double BASE_H = 394.0;
  // column starts, as fractions of the row width
  private static final double COL_DECK = 0.04,
      COL_WHERE = 0.30,
      COL_ROLE = 0.48,
      COL_PERM = 0.60,
      COL_END = 0.82;
  // the CHANGE button sits at the right end of a row, as fractions of the row width
  private static final double BTN_X = 0.84, BTN_W = 0.13;

  private final double dim;
  private final ManagePermissionsViewModel viewModel;
  private final ManagePermissionsController controller;
  private final DeckAccessHandler accessHandler; // saves a deck's new access; throws to refuse

  private final OutlinedLabel titleFlash;
  private final OutlinedLabel heading;
  private final RoundedBox box = new RoundedBox();
  private final Header header;
  private final ListPanel listPanel = new ListPanel();
  private final JScrollPane scroll = new JScrollPane(listPanel);
  private final JLabel message = new JLabel("", SwingConstants.CENTER);
  private final Font rowFont;

  private int sc(double v) {
    return (int) Math.round(v * dim);
  }

  public ManagePermissionsPanel(
      int width,
      ViewManagerModel viewManagerModel,
      ManagePermissionsViewModel viewModel,
      ManagePermissionsController controller,
      DeckAccessHandler accessHandler) {
    this.dim = width / BASE_W;
    this.viewModel = viewModel;
    this.controller = controller;
    this.accessHandler = accessHandler;
    int height = sc(BASE_H);

    setLayout(null);
    setPreferredSize(new Dimension(width, height));

    // --- FlashShare title (top-left, back to settings) ---
    titleFlash = new OutlinedLabel("FlashShare");
    Font f1 = FontLoader.loadDamion((float) (26f * dim));
    styleAndFit(titleFlash, 0.9, f1, 2, 3);
    titleFlash.setLocation(0, 0);
    LabelHoverZoom.attach(
        titleFlash,
        f1,
        (float) (0.9 * dim),
        sc(2),
        sc(3),
        sc(8),
        1.08,
        () -> viewManagerModel.navigate(SettingsViewModel.VIEW_NAME, false));

    // --- Heading (centered) ---
    heading = new OutlinedLabel("PERMISSIONS");
    styleAndFit(heading, 1.2, FontLoader.loadAdlam((float) (36f * dim)), 1, 2);
    heading.setLocation((width - heading.getWidth()) / 2, sc(4));

    // --- Container, column titles, scrolling list ---
    rowFont = FontLoader.loadAdlam((float) sc(12)).deriveFont(Font.BOLD);
    int boxX = (int) Math.round(width * 0.10);
    int boxW = (int) Math.round(width * 0.80);
    int boxY = (int) Math.round(height * 0.24);
    int boxH = (int) Math.round(height * 0.66);
    int pad = sc(14);
    int headerH = sc(22);

    box.setBounds(boxX, boxY, boxW, boxH);
    header = new Header();
    header.setBounds(boxX + pad, boxY + pad, boxW - 2 * pad, headerH);

    int listY = boxY + pad + headerH + sc(4);
    scroll.setBounds(boxX + pad, listY, boxW - 2 * pad, boxY + boxH - pad - listY);
    scroll.setBorder(null);
    scroll.setOpaque(false);
    scroll.getViewport().setOpaque(false);
    scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    scroll.getVerticalScrollBar().setUnitIncrement(sc(16));

    message.setFont(rowFont);
    message.setBounds(boxX + pad, listY, boxW - 2 * pad, scroll.getHeight());

    add(titleFlash);
    add(heading);
    add(header);
    add(message);
    add(scroll);
    add(box); // added last, then sent to the back
    setComponentZOrder(box, getComponentCount() - 1);

    viewModel.addPropertyChangeListener(
        evt -> {
          if (ManagePermissionsViewModel.ROWS_CHANGED.equals(evt.getPropertyName())) {
            showRows();
          }
        });

    Theme.addListener(this::applyTheme);
    applyTheme();
  }

  /**
   * The view manager adds this panel each time it is shown, so reload then.
   */
  @Override
  public void addNotify() {
    super.addNotify();
    controller.execute();
  }

  private void showRows() {
    listPanel.removeAll();
    List<ManagePermissionsViewModel.RowInfo> rows = viewModel.getRows();
    for (ManagePermissionsViewModel.RowInfo row : rows) {
      listPanel.add(new RowPanel(row));
      listPanel.add(Box.createVerticalStrut(sc(6)));
    }
    boolean empty = rows.isEmpty();
    message.setText(
        !viewModel.getError().isEmpty()
            ? viewModel.getError()
            : empty ? "You don't have any decks yet." : "");
    message.setVisible(empty);
    scroll.setVisible(!empty);
    header.setVisible(!empty);
    listPanel.revalidate();
    scroll.getVerticalScrollBar().setValue(0);
    repaint();
  }

  private void styleAndFit(
      OutlinedLabel label, double strokeW, Font f, int shadowX, int shadowY) {
    label.setFont(f);
    label.setStrokeWidth((float) (strokeW * dim));
    label.setShadowColor(new Color(0, 20, 40, 150));
    label.setShadowOffset(sc(shadowX), sc(shadowY));
    FontMetrics fm = label.getFontMetrics(f);
    int pad = sc(8);
    label.setSize(fm.stringWidth(label.getText()) + 2 * pad, fm.getHeight() + 2 * pad);
  }

  private void applyTheme() {
    setBackground(Theme.background());
    titleFlash.setForeground(Theme.flashFill());
    titleFlash.setStrokeColor(Theme.flashStroke());
    heading.setForeground(Theme.headingFill());
    heading.setStrokeColor(Theme.headingStroke());
    message.setForeground(Theme.containerBorder()); // readable on the container in both modes
    repaint();
  }

  private static String fit(String text, FontMetrics fm, int maxWidth) {
    if (fm.stringWidth(text) <= maxWidth) {
      return text;
    }
    int n = text.length();
    while (n > 0 && fm.stringWidth(text.substring(0, n) + "...") > maxWidth) {
      n--;
    }
    return text.substring(0, n) + "...";
  }

  /**
   * Draws four columns of text on one line, each clipped to its own column.
   */
  private void drawColumns(Graphics2D g2, int w, int h, String[] texts) {
    g2.setFont(rowFont);
    FontMetrics fm = g2.getFontMetrics();
    double[] starts = {COL_DECK, COL_WHERE, COL_ROLE, COL_PERM, COL_END};
    int baseline = (h - fm.getHeight()) / 2 + fm.getAscent();
    for (int i = 0; i < texts.length; i++) {
      int x = (int) Math.round(w * starts[i]);
      int colW = (int) Math.round(w * starts[i + 1]) - x - sc(8);
      g2.drawString(fit(texts[i], fm, colW), x, baseline);
    }
  }

  // ----- small components -----

  /**
   * Asks for a new permission and saves it. Only the owner's rows offer this.
   */
  private void changePermission(ManagePermissionsViewModel.RowInfo row) {
    Window owner = SwingUtilities.getWindowAncestor(this);
    if (row.isPublic) {
      int answer =
          JOptionPane.showConfirmDialog(
              this,
              "\""
                  + row.deckName
                  + "\" is public. Setting a permission makes it private.\n"
                  + "Continue?",
              "Change permission",
              JOptionPane.YES_NO_OPTION,
              JOptionPane.QUESTION_MESSAGE);
      if (answer != JOptionPane.YES_OPTION) {
        return;
      }
    }
    String current = row.isPublic ? "" : row.permission;
    String permission = DeckDialogs.showSetPermission(owner, current);
    if (permission == null || permission.equals(current)) {
      return;
    } // cancelled, or nothing changed
    try {
      accessHandler.accessChanged(row.deckId, false, permission); // saved to storage first
    } catch (RuntimeException ex) {
      JOptionPane.showMessageDialog(
          this,
          ex.getMessage(),
          "Could not change permission",
          JOptionPane.WARNING_MESSAGE);
      return;
    }
    controller.execute(); // reload the list from storage
  }

  /**
   * One deck: a rounded tile that stays visible against the container in both themes.
   */
  private final class RowPanel extends JComponent {
    private final ManagePermissionsViewModel.RowInfo row;
    private final String[] texts;
    private boolean hoverButton;

    RowPanel(ManagePermissionsViewModel.RowInfo row) {
      this.row = row;
      texts = new String[]{row.deckName, row.location, row.role, row.permission};
      setOpaque(false);
      Dimension d = new Dimension(10, sc(38));
      setPreferredSize(d);
      setMinimumSize(d);
      setMaximumSize(new Dimension(Integer.MAX_VALUE, d.height));

      MouseAdapter mouse =
          new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
              boolean over = row.canChange && buttonRect().contains(e.getPoint());
              if (over != hoverButton) {
                hoverButton = over;
                setCursor(
                    Cursor.getPredefinedCursor(
                        over ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                repaint();
              }
            }

            @Override
            public void mouseExited(MouseEvent e) {
              hoverButton = false;
              repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
              if (row.canChange && buttonRect().contains(e.getPoint())) {
                changePermission(row);
              }
            }
          };
      addMouseListener(mouse);
      addMouseMotionListener(mouse);
    }

    private Rectangle buttonRect() {
      int h = getHeight() - sc(10);
      return new Rectangle(
          (int) Math.round(getWidth() * BTN_X),
          (getHeight() - h) / 2,
          (int) Math.round(getWidth() * BTN_W),
          h);
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(
          RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g2.setColor(Theme.tileFill());
      g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
      g2.setColor(Theme.cardText());
      drawColumns(g2, getWidth(), getHeight(), texts);

      if (row.canChange) { // light pill with the tile colour as text
        Rectangle b = buttonRect();
        g2.setColor(hoverButton ? Theme.cardText() : Theme.containerFill());
        g2.fillRoundRect(b.x, b.y, b.width, b.height, b.height, b.height);
        g2.setColor(Theme.tileFill());
        g2.setFont(rowFont.deriveFont(rowFont.getSize2D() * 0.85f));
        FontMetrics fm = g2.getFontMetrics();
        String label = "CHANGE";
        g2.drawString(
            label,
            b.x + (b.width - fm.stringWidth(label)) / 2,
            b.y + (b.height - fm.getHeight()) / 2 + fm.getAscent());
      }
      g2.dispose();
    }
  }

  /**
   * The column titles above the list.
   */
  private final class Header extends JComponent {
    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(
          RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g2.setColor(Theme.containerBorder());
      drawColumns(
          g2,
          getWidth(),
          getHeight(),
          new String[]{"DECK", "LOCATION", "ROLE", "PERMISSION"});
      g2.dispose();
    }
  }

  /**
   * Vertical list that is always as wide as the scroll pane's viewport.
   */
  private static final class ListPanel extends JPanel implements Scrollable {
    ListPanel() {
      setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
      setOpaque(false);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
      return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
      return Math.max(16, r.height - 16);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
      return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
      return false;
    }
  }

  /**
   * The rounded container behind the list, in the same colours as the other screens' boxes.
   */
  private static final class RoundedBox extends JComponent {
    RoundedBox() {
      setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      int w = getWidth(), h = getHeight();
      int arc = Math.min(w, h) / 8;
      g2.setColor(Theme.containerFill());
      g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
      g2.setColor(Theme.containerBorder());
      g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
      g2.dispose();
    }
  }
}
