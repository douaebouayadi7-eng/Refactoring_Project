package Hotel.controller.room;

import Hotel.domain.room.RoomSummary;
import Hotel.service.room.RoomService;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingWorker;

public final class RoomSearchController {
    public interface View {
        boolean isDisplayable();
        void setLoading(boolean loading);
        void showRooms(List<RoomSummary> rooms);
        void showLoadFailure();
    }

    private static final Logger LOGGER= Logger.getLogger(RoomSearchController.class.getName());
    private final RoomService rooms;
    private final View view;
    private boolean loading;

    // dependency injection
    public RoomSearchController(RoomService rooms, View view) {
        this.rooms= Objects.requireNonNull(rooms);
        this.view= Objects.requireNonNull(view);
    }

    public void search(String bedType, boolean availableOnly) {
        if (loading) {
            return;
        }
        loading=true;
        view.setLoading(true);
        // template method
        new SwingWorker<List<RoomSummary>, Void>() {
            @Override
            protected List<RoomSummary> doInBackground() throws Exception {
                return rooms.search(bedType, availableOnly);
            }

            @Override
            protected void done() {
                loading=false;
                if (!view.isDisplayable()) {
                    return;
                }
                try {
                    view.showRooms(get());
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    view.showLoadFailure();
                } catch (ExecutionException failure) {
                    LOGGER.log(Level.SEVERE, "Room search failed", failure.getCause());
                    view.showLoadFailure();
                } finally {
                    view.setLoading(false);
                }
            }
        }.execute();
    }
}
