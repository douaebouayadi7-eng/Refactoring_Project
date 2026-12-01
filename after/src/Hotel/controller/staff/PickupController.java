package Hotel.controller.staff;

import Hotel.domain.staff.DriverDetails;
import Hotel.repository.staff.DriverRepository;

import javax.swing.SwingWorker;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;

public final class PickupController {
    public interface View {
        boolean isDisplayable();
        void setLoading(boolean loading);
        void showDrivers(List<DriverDetails> drivers, boolean populateCarChoices);
        void showLoadFailure();
    }

    private final DriverRepository drivers;
    private final View view;

    public PickupController(DriverRepository drivers, View view) {
        this.drivers = drivers;
        this.view = view;
    }

    public void open() {
        load(null, true);
    }

    public void search(String carName) {
        load(carName, false);
    }

    private void load(String carName, boolean populateCarChoices) {
        view.setLoading(true);
        new SwingWorker<List<DriverDetails>, Void>() {
            @Override
            protected List<DriverDetails> doInBackground() throws SQLException {
                return drivers.findAvailable(carName);
            }

            @Override
            protected void done() {
                if (!view.isDisplayable()) {
                    return;
                }
                view.setLoading(false);
                try {
                    view.showDrivers(get(), populateCarChoices);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    view.showLoadFailure();
                } catch (ExecutionException exception) {
                    view.showLoadFailure();
                }
            }
        }.execute();
    }
}
