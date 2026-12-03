package Hotel.controller.guest;

import Hotel.domain.guest.GuestSummary;
import Hotel.service.guest.StayService;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingWorker;

public final class GuestListController {
    public interface View {
        boolean isDisplayable();
        void setLoading(boolean loading);
        void showGuests(List<GuestSummary> guests);
        void showLoadFailure();
    }

    private static final Logger LOGGER= Logger.getLogger(GuestListController.class.getName());
    private final StayService stays;
    private final View view;
    private boolean loading;

    // dependency injection
    public GuestListController(StayService stays, View view) {
        this.stays= Objects.requireNonNull(stays);
        this.view= Objects.requireNonNull(view);
    }

    public void load() {
        if (loading) {
            return;
        }
        loading=true;
        view.setLoading(true);
        // template method
        new SwingWorker<List<GuestSummary>, Void>() {
            @Override
            protected List<GuestSummary> doInBackground() throws Exception {
                return stays.listGuests();
            }

            @Override
            protected void done() {
                loading=false;
                if (!view.isDisplayable()) {
                    return;
                }
                try {
                    view.showGuests(get());
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    view.showLoadFailure();
                } catch (ExecutionException failure) {
                    LOGGER.log(Level.SEVERE, "Guest list could not be loaded", failure.getCause());
                    view.showLoadFailure();
                } finally {
                    view.setLoading(false);
                }
            }
        }.execute();
    }
}
