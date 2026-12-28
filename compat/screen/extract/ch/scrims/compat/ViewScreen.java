package ch.scrims.compat;

import ch.scrims.MechanicsTraining;
import ch.scrims.core.ui.Dashboard;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ViewScreen extends Screen {
	private final Screen parent;
	private final Dashboard dashboard;

	private ViewScreen(Screen parent) {
		super(Component.translatable("mechanicstraining.title"));
		this.parent = parent;
		this.dashboard = new Dashboard(MechanicsTraining.TEXTS, MechanicsTraining.store(),
				MechanicsTraining.settings(), this::onClose);
	}

	public static ViewScreen create(Screen parent) {
		return new ViewScreen(parent);
	}

	public static void open(Screen parent) {
		Screens.open(create(parent));
	}

	public Dashboard dashboard() {
		return dashboard;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		dashboard.render(new McCanvas(graphics), mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return dashboard.click(event.x(), event.y());
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		return dashboard.drag(event.x());
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		return dashboard.release();
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		dashboard.scroll(mouseX, vertical);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		Screens.open(parent);
	}
}
