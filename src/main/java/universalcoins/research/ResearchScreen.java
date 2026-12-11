package universalcoins.research;

import java.io.IOException;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;
import universalcoins.UniversalCoins;
import universalcoins.research.ResearchNetwork.Action;
import universalcoins.research.ResearchNetwork.Request;
import universalcoins.research.ResearchNetwork.Update;
import universalcoins.research.ResearchOdds.Rank;
import universalcoins.research.ResearchView.BannerInfo;
import universalcoins.research.ResearchView.Notice;
import universalcoins.research.ResearchView.Page;
import universalcoins.research.ResearchView.PageType;
import universalcoins.research.ResearchView.Row;
import universalcoins.research.ResearchView.StackPreview;

@SideOnly(Side.CLIENT)
public final class ResearchScreen extends GuiContainer {
    private static final int TITLE = 0xe8f2f7;
    private static final int LABEL = 0xb0c2cc;
    private static final int ACCENT = 0x75eee0;
    private static final int GRID_X = 9;
    private static final int GRID_Y = 122;
    private static final int CELL = 18;
    private static final int MAX_WAIT = 120;

    private final GuiButton[] tabs = new GuiButton[ResearchBanner.PLAYABLE.length];
    private final GuiButton[] ranks = new GuiButton[Rank.ALL.length];
    private final DateFormat date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.US);
    private GuiButton history;
    private GuiButton payment;
    private GuiButton pullOne;
    private GuiButton pullTen;
    private GuiButton previous;
    private GuiButton next;

    private ResearchBanner selected = ResearchBanner.WEAPONS;
    private Rank rank = Rank.S;
    private Page page;
    private ResearchView view;
    private Notice notice = Notice.NONE;
    private long session;
    private int sequence;
    private int waitTicks;
    private boolean pending;
    private boolean cardPayment;
    private String coinsLabel = "";
    private String cardLabel = "";
    private String oddsLabel = "";
    private String pityLabel = "";

    public ResearchScreen(ResearchMenu menu) {
        super(menu);
        xSize = 300;
        ySize = 238;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.clear();
        history = add(10, 230, 4, 61, 16, "research.history");
        for (ResearchBanner banner : ResearchBanner.PLAYABLE) {
            int index = banner.ordinal();
            tabs[index] = add(index, 9 + index % 3 * 95, 23 + index / 3 * 19, 92, 17, banner.text("short"));
        }
        for (Rank value : Rank.ALL) {
            ranks[value.ordinal()] = add(20 + value.ordinal(), 9 + value.ordinal() * 24, 101, 22, 16, value.name());
        }
        previous = add(30, 90, 101, 18, 16, "<");
        next = add(31, 163, 101, 18, 16, ">");
        payment = add(40, 196, 88, 95, 16, "research.pay.coins");
        pullOne = add(41, 196, 107, 95, 17, "research.pull.one");
        pullTen = add(42, 196, 127, 95, 17, "research.pull.ten");
        updateButtons();
    }

    private GuiButton add(int id, int x, int y, int width, int height, String label) {
        return addButton(new GuiButton(id, guiLeft + x, guiTop + y, width, height, I18n.format(label)));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        // Forge assigns the client window ID after initGui returns.
        if ((session == 0 && !pending) || (pending && ++waitTicks >= MAX_WAIT)) {
            hello();
        }
    }

    private void hello() {
        session = 0;
        pending = true;
        waitTicks = 0;
        rank = Rank.S;
        UniversalCoins.snw.sendToServer(new Request(inventorySlots.windowId, 0, 0, Action.HELLO, selected, 0, 0, false));
    }

    private void request(Action action, int value, int targetPage) {
        if (session == 0 || pending) {
            return;
        }
        pending = true;
        waitTicks = 0;
        notice = Notice.NONE;
        UniversalCoins.snw.sendToServer(new Request(inventorySlots.windowId, session, ++sequence, action,
                selected, value, targetPage, cardPayment));
        updateButtons();
    }

    static void receive(Update update) {
        if (Minecraft.getMinecraft().currentScreen instanceof ResearchScreen) {
            ((ResearchScreen) Minecraft.getMinecraft().currentScreen).apply(update);
        }
    }

    private void apply(Update update) {
        if (inventorySlots.windowId != update.windowId || (session != 0 && session != update.session)) {
            return;
        }
        if (update.sequence < 0) {
            if (session == update.session) {
                view = update.view;
                updateButtons();
            }
            return;
        }
        if (session != 0 && update.sequence != sequence) {
            return;
        }
        session = update.session;
        sequence = update.sequence;
        view = update.view;
        if (update.page != null) {
            page = update.page;
        }
        notice = update.notice;
        pending = false;
        updateButtons();
    }

    private void updateButtons() {
        boolean ready = view != null && !pending;
        boolean showPool = page == null || page.type == PageType.POOL;
        for (ResearchBanner banner : ResearchBanner.PLAYABLE) {
            GuiButton button = tabs[banner.ordinal()];
            button.enabled = ready && (selected != banner || !showPool);
            button.displayString = (selected == banner ? TextFormatting.AQUA.toString() : "") + I18n.format(banner.text("short"));
        }
        for (Rank value : Rank.ALL) {
            GuiButton button = ranks[value.ordinal()];
            button.visible = showPool;
            button.enabled = ready && value != rank && banner().unavailable.isEmpty();
            button.displayString = (rank == value ? rankColor(value).toString() : "") + value.name();
        }
        history.enabled = ready;
        history.displayString = I18n.format(showPool ? "research.history" : "research.pool");
        payment.enabled = ready;
        payment.displayString = I18n.format(cardPayment ? "research.pay.card" : "research.pay.coins");

        long balance = view == null ? -1 : cardPayment ? view.card : view.coins;
        BannerInfo info = banner();
        int price = info == null ? 0 : info.price;
        boolean available = ready && info.unavailable.isEmpty();
        pullOne.enabled = available && balance >= price;
        pullTen.enabled = available && balance >= (long) price * 10;
        pullOne.displayString = price == 0 ? I18n.format("research.pull.one") : I18n.format("research.pull.price.one", coins(price));
        pullTen.displayString = price == 0 ? I18n.format("research.pull.ten") : I18n.format("research.pull.price.ten", coins(10L * price));
        previous.enabled = ready && page != null && page.page > 0;
        next.enabled = ready && page != null && (page.page + 1) * ResearchView.PAGE_SIZE < page.total;
        refreshLabels(info);
    }

    private void refreshLabels(BannerInfo info) {
        coinsLabel = view == null ? "" : I18n.format("research.balance.coins", coins(view.coins));
        if (view == null) {
            cardLabel = "";
        } else if (view.card >= 0) {
            cardLabel = I18n.format("research.balance.card", coins(view.card));
        } else {
            cardLabel = I18n.format(view.hasCard ? "research.card.invalid" : "research.card.insert");
        }

        if (info == null || !info.unavailable.isEmpty()) {
            oddsLabel = "";
            pityLabel = "";
        } else {
            oddsLabel = I18n.format("research.odds", rate(info.odds.sRate), rate(info.odds.aRate),
                    rate(ResearchOdds.SCALE - info.odds.sRate - info.odds.aRate));
            pityLabel = I18n.format("research.pity", info.sinceS, info.odds.sPity, info.sinceA, info.odds.aPity);
        }
    }

    private BannerInfo banner() {
        return view == null ? null : view.banners[selected.ordinal()];
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        int id = button.id;
        if (id >= 0 && id < tabs.length) {
            selected = ResearchBanner.PLAYABLE[id];
            rank = Rank.S;
            request(Action.POOL, rank.ordinal(), 0);
        } else if (id >= 20 && id < 20 + ranks.length) {
            rank = Rank.ALL[id - 20];
            request(Action.POOL, rank.ordinal(), 0);
        } else if (button == history) {
            if (page != null && page.type != PageType.POOL) {
                request(Action.POOL, rank.ordinal(), 0);
            } else {
                request(Action.HISTORY, 0, 0);
            }
        } else if (button == previous || button == next) {
            changePage(button == previous ? -1 : 1);
        } else if (button == payment) {
            cardPayment = !cardPayment;
            updateButtons();
        } else if (button == pullOne || button == pullTen) {
            request(Action.PULL, button == pullOne ? 1 : 10, 0);
        }
    }

    private void changePage(int delta) {
        if (page == null || page.type == PageType.RESULTS
                || (delta < 0 && !previous.enabled) || (delta > 0 && !next.enabled)) {
            return;
        }
        request(page.type == PageType.POOL ? Action.POOL : Action.HISTORY, rank.ordinal(), page.page + delta);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        int x = Mouse.getEventX() * width / mc.displayWidth - guiLeft;
        int y = height - Mouse.getEventY() * height / mc.displayHeight - 1 - guiTop;
        if (wheel != 0 && x >= GRID_X && x < GRID_X + ResearchView.PAGE_SIZE * CELL && y >= 100 && y < 141) {
            changePage(wheel > 0 ? -1 : 1);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, 0xff647986);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 1, guiTop + ySize - 1, 0xff18252e);
        drawRect(guiLeft + 8, guiTop + 61, guiLeft + 292, guiTop + 62, 0xff394e5b);
        drawRect(guiLeft + 8, guiTop + 155, guiLeft + 292, guiTop + 156, 0xff394e5b);
        for (net.minecraft.inventory.Slot slot : inventorySlots.inventorySlots) {
            drawCell(slot.xPos, slot.yPos, 0xff718591);
        }
        for (int i = 0; i < ResearchView.PAGE_SIZE; i++) {
            Row row = page == null || i >= page.rows.size() ? null : page.rows.get(i);
            int border = row == null ? 0xff394e5b : border(row.rank);
            drawCell(GRID_X + CELL * i, GRID_Y, border);
        }
    }

    private void drawCell(int x, int y, int color) {
        x += guiLeft;
        y += guiTop;
        drawRect(x - 1, y - 1, x + 17, y + 17, color);
        drawRect(x, y, x + 16, y + 16, 0xff0b141c);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format("research.title"), 9, 9, TITLE);
        fontRenderer.drawString(fontRenderer.trimStringToWidth(I18n.format(selected.text("name")), 182), 9, 66, TITLE);
        BannerInfo info = banner();
        fontRenderer.drawString(oddsLabel, 9, 78, LABEL);
        fontRenderer.drawString(pityLabel, 9, 89, ACCENT);
        fontRenderer.drawString(fontRenderer.trimStringToWidth(coinsLabel, 75), 196, 66, TITLE);
        fontRenderer.drawString(fontRenderer.trimStringToWidth(cardLabel, 75), 196, 77, LABEL);

        if (page != null) {
            if (page.type != PageType.POOL) {
                fontRenderer.drawString(I18n.format(page.type == PageType.HISTORY ? "research.history" : "research.results"),
                        GRID_X, 106, TITLE);
            }
            int pages = Math.max(1, (page.total + ResearchView.PAGE_SIZE - 1) / ResearchView.PAGE_SIZE);
            String pageLabel = I18n.format("research.page", page.page + 1, pages);
            fontRenderer.drawString(pageLabel, 135 - fontRenderer.getStringWidth(pageLabel) / 2, 106, LABEL);
            drawItems(page);
        }
        String status = status(info);
        fontRenderer.drawString(fontRenderer.trimStringToWidth(status, 279), 9, 144, notice == Notice.AWARDED ? ACCENT : LABEL);
    }

    private String status(BannerInfo info) {
        if (pending) {
            return I18n.format("research.waiting");
        }
        if (notice != Notice.NONE) {
            return I18n.format("research.notice." + notice.name().toLowerCase(Locale.ROOT));
        }
        if (info != null && !info.unavailable.isEmpty()) {
            return I18n.format("research.unavailable." + info.unavailable);
        }
        return "";
    }

    private void drawItems(Page page) {
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < page.rows.size(); i++) {
            Row row = page.rows.get(i);
            if (row.items.isEmpty() || row.items.get(0).stack.isEmpty()) {
                continue;
            }
            StackPreview item = row.items.get(0);
            int x = GRID_X + i * CELL;
            itemRender.renderItemAndEffectIntoGUI(item.stack, x, GRID_Y);
            String overlay = row.items.size() > 1 ? "+" + (row.items.size() - 1) : null;
            itemRender.renderItemOverlayIntoGUI(fontRenderer, item.stack, x, GRID_Y, overlay);
        }
        RenderHelper.disableStandardItemLighting();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        int x = mouseX - guiLeft;
        int y = mouseY - guiTop;
        if (page != null && x >= GRID_X && y >= GRID_Y && y < GRID_Y + CELL) {
            int index = (x - GRID_X) / CELL;
            if (index < page.rows.size()) {
                drawHoveringText(tooltip(page.rows.get(index)), mouseX, mouseY);
            }
        } else if (x >= GRID_X && x < 189 && y >= 64 && y < 99 && banner() != null) {
            showBannerHelp(mouseX, mouseY);
        } else if (x >= 195 && x < 291 && y >= 65 && y < 85 && view != null
                && (x < ResearchMenu.CARD_X || !view.hasCard)) {
            drawHoveringText(paymentHelp(), mouseX, mouseY);
        }
    }

    private void showBannerHelp(int mouseX, int mouseY) {
        BannerInfo info = banner();
        List<String> lines = new ArrayList<>(fontRenderer.listFormattedStringToWidth(I18n.format(selected.text("desc")), 205));
        if (info.unavailable.isEmpty()) {
            lines.addAll(fontRenderer.listFormattedStringToWidth(I18n.format("research.guarantees", info.odds.sPity,
                    info.odds.aPity), 205));
        }
        drawHoveringText(lines, mouseX, mouseY);
    }

    private List<String> paymentHelp() {
        List<String> lines = new ArrayList<>();
        lines.add(I18n.format("research.balance.coins", coins(view.coins)));
        if (view.card >= 0) {
            lines.add(I18n.format("research.balance.card", coins(view.card)));
        }
        lines.addAll(fontRenderer.listFormattedStringToWidth(I18n.format("research.payment.help"), 205));
        return lines;
    }

    private List<String> tooltip(Row row) {
        boolean preview = page.type == PageType.POOL;
        List<String> lines = new ArrayList<>();
        lines.add(rankColor(row.rank) + I18n.format("research.rank", row.rank.name()));
        if (preview) {
            lines.add(I18n.format("research.tier.chance", ratio(row.weight, row.totalWeight)));
        } else if (page.type == PageType.HISTORY) {
            lines.add(I18n.format(row.banner.text("short")));
            lines.add(I18n.format("research.history.paid", coins(row.cost), date.format(new Date(row.time))));
        }
        for (StackPreview item : row.items) {
            if (item.stack.isEmpty()) {
                lines.add(I18n.format("research.removed_item"));
                continue;
            }
            List<String> details = new ArrayList<>(getItemToolTip(item.stack));
            String count = item.min == item.stack.getCount() ? Integer.toString(item.min) : item.min + "-" + item.stack.getCount();
            List<String> first = details.isEmpty() ? Collections.singletonList(item.stack.getDisplayName()) : details;
            lines.add(TextFormatting.RESET + count + "x " + first.get(0));
            if (details.size() > 1) {
                lines.addAll(details.subList(1, details.size()));
            }
        }
        return lines;
    }

    private static String coins(long amount) {
        return String.format(Locale.US, "%,d", amount);
    }

    private static String rate(int basisPoints) {
        return String.format(Locale.US, "%.2f%%", basisPoints / 100.0);
    }

    private static String ratio(int weight, int total) {
        return String.format(Locale.US, "%.3g%%", 100.0 * weight / total);
    }

    private static TextFormatting rankColor(Rank rank) {
        switch (rank) {
            case S: return TextFormatting.GOLD;
            case A: return TextFormatting.LIGHT_PURPLE;
            default: return TextFormatting.AQUA;
        }
    }

    private static int border(Rank rank) {
        switch (rank) {
            case S: return 0xffa88343;
            case A: return 0xff9374b0;
            default: return 0xff477b93;
        }
    }
}
