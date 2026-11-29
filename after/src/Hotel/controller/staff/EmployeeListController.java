package Hotel.controller.staff;

import Hotel.domain.staff.EmployeeDetails;
import Hotel.service.staff.EmployeeService;

import javax.swing.SwingWorker;
import java.util.List;
import java.util.concurrent.ExecutionException;

public final class EmployeeListController {
    public interface View {
        boolean isDisplayable();
        void showEmployees(List<EmployeeDetails> employees);
        void showLoadFailure();
    }

    private final EmployeeService employees;
    private final View view;

    public EmployeeListController(EmployeeService employees, View view) {
        this.employees = employees;
        this.view = view;
    }

    public void load(boolean managersOnly) {
        new SwingWorker<List<EmployeeDetails>, Void>() {
            @Override
            protected List<EmployeeDetails> doInBackground() throws Exception {
                return managersOnly ? employees.listManagers() : employees.listEmployees();
            }

            @Override
            protected void done() {
                if (!view.isDisplayable()) {
                    return;
                }
                try {
                    view.showEmployees(get());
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
