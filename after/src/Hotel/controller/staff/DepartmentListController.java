package Hotel.controller.staff;

import Hotel.domain.staff.DepartmentDetails;
import Hotel.repository.staff.DepartmentRepository;

import javax.swing.SwingWorker;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;

public final class DepartmentListController {
    public interface View {
        boolean isDisplayable();
        void showDepartments(List<DepartmentDetails> departments);
        void showLoadFailure();
    }

    private final DepartmentRepository departments;
    private final View view;

    public DepartmentListController(DepartmentRepository departments, View view) {
        this.departments = departments;
        this.view = view;
    }

    public void load() {
        new SwingWorker<List<DepartmentDetails>, Void>() {
            @Override
            protected List<DepartmentDetails> doInBackground() throws SQLException {
                return departments.findAll();
            }

            @Override
            protected void done() {
                if (!view.isDisplayable()) {
                    return;
                }
                try {
                    view.showDepartments(get());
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
