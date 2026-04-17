package com.example.finance;

import com.example.finance.model.FinanceSummary;
import com.example.finance.model.Settlement;
import com.example.finance.model.Transaction;
import com.example.finance.model.TransactionRow;
import com.example.finance.model.TransactionType;
import com.example.finance.service.TransactionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class FinanceTrackerController {
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter CSV_DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    @FXML
    private TextField titleField;
    @FXML
    private TextField amountField;
    @FXML
    private ComboBox<TransactionType> typeComboBox;
    @FXML
    private DatePicker transactionDatePicker;
    @FXML
    private TextArea noteArea;
    @FXML
    private Label formModeLabel;
    @FXML
    private Button addButton;
    @FXML
    private Button updateButton;
    @FXML
    private Button deleteButton;
    @FXML
    private DatePicker fromDatePicker;
    @FXML
    private DatePicker toDatePicker;
    @FXML
    private Label incomeValueLabel;
    @FXML
    private Label expenseValueLabel;
    @FXML
    private Label balanceValueLabel;
    @FXML
    private Label transactionCountLabel;
    @FXML
    private Label settlementInfoLabel;
    @FXML
    private ListView<Settlement> settlementListView;
    @FXML
    private Label settlementDetailTitleLabel;
    @FXML
    private Label settlementDetailMetaLabel;
    @FXML
    private Label settlementDetailTotalLabel;
    @FXML
    private ListView<String> settlementTransactionListView;
    @FXML
    private TableView<TransactionRow> transactionTable;
    @FXML
    private TableColumn<TransactionRow, LocalDate> dateColumn;
    @FXML
    private TableColumn<TransactionRow, String> titleColumn;
    @FXML
    private TableColumn<TransactionRow, String> typeColumn;
    @FXML
    private TableColumn<TransactionRow, Long> amountColumn;
    @FXML
    private TableColumn<TransactionRow, String> noteColumn;
    @FXML
    private TableColumn<TransactionRow, Long> runningBalanceColumn;

    private final TransactionService transactionService = new TransactionService();
    private Integer editingTransactionId;
    private Settlement activeSettlement;
    private Set<Integer> activeSettlementTransactionIds = new HashSet<>();

    @FXML
    public void initialize() {
        typeComboBox.setItems(FXCollections.observableArrayList(TransactionType.values()));
        typeComboBox.setValue(TransactionType.EXPENSE);
        typeComboBox.setCellFactory(listView -> new TransactionTypeCell());
        typeComboBox.setButtonCell(new TransactionTypeCell());

        transactionDatePicker.setValue(LocalDate.now());

        dateColumn.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().getTransactionDate()));
        titleColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(cellData.getValue().getTitle()));
        typeColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(cellData.getValue().getTypeLabel()));
        amountColumn.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getAmount()));
        noteColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(cellData.getValue().getNote()));
        runningBalanceColumn.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getRunningBalance()));

        transactionTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        settlementListView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        transactionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        amountColumn.setCellFactory(column -> new CurrencyCell());
        runningBalanceColumn.setCellFactory(column -> new CurrencyCell());
        transactionTable.setRowFactory(tableView -> createTransactionRow());
        transactionTable.getSelectionModel().getSelectedItems().addListener(
                (ListChangeListener<TransactionRow>) change -> handleSelectionChanged());
        settlementListView.setCellFactory(
                listView -> new SettlementCell());
        settlementListView.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue)
                        -> handleSettlementSelectionChanged(newValue));

        resetFormState();
        settlementInfoLabel.setText("Chưa có mốc quyết toán");
        initializeDateFilters();
        loadSettlements(null);
        loadTransactions();
    }

    @FXML
    private void handleAddTransaction() {
        TransactionFormData formData = readFormData();
        if (formData == null) {
            return;
        }
        try {
            transactionService.addTransaction(formData.title, formData.amount, formData.type, formData.transactionDate, formData.note);
            clearForm();
            loadTransactions();
        } catch (SQLException exception) {
            showError("Không lưu được giao dịch", exception.getMessage());
        }
    }

    @FXML
    private void handleUpdateTransaction() {
        if (editingTransactionId == null) {
            showError("Chưa chọn giao dịch", "Chọn một dòng trong bảng để cập nhật.");
            return;
        }
        TransactionFormData formData = readFormData();
        if (formData == null) {
            return;
        }
        try {
            transactionService.updateTransaction(editingTransactionId, formData.title, formData.amount, formData.type, formData.transactionDate, formData.note);
            clearForm();
            loadTransactions();
        } catch (SQLException exception) {
            showError("Không cập nhật được giao dịch", exception.getMessage());
        }
    }

    @FXML
    private void handleDeleteTransaction() {
        TransactionRow selectedRow = getSingleSelectedRow();
        if (selectedRow == null) {
            showError("Chưa chọn giao dịch", "Chọn một dòng trong bảng để xóa.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Finance Tracker");
        alert.setHeaderText("Xóa giao dịch đã chọn?");
        alert.setContentText(selectedRow.getTitle() + " - " + formatCurrency(Math.abs(selectedRow.getAmount())));
        if (alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            transactionService.deleteTransaction(selectedRow.getId());
            clearForm();
            loadTransactions();
        } catch (SQLException exception) {
            showError("Không xóa được giao dịch", exception.getMessage());
        }
    }

    @FXML
    private void handleNewTransaction() {
        clearForm();
    }

    @FXML
    private void handleSettleFilteredRange() {
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();
        if (fromDate == null || toDate == null) {
            showError("Thiếu khoảng ngày", "Chọn ngày bắt đầu và ngày kết thúc để quyết toán.");
            return;
        }
        if (fromDate.isAfter(toDate)) {
            showError("Khoảng ngày không hợp lệ", "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
            return;
        }

        try {
            List<Transaction> transactions = transactionService.getTransactions(fromDate, toDate);
            if (transactions.isEmpty()) {
                showError("Không có dữ liệu", "Không có giao dịch nào trong khoảng ngày đã chọn.");
                return;
            }

            Settlement settlement = transactionService.createSettlement(
                    "Quyết toán từ " + fromDate + " đến " + toDate,
                    transactions
            );
            loadSettlements(settlement.getId());
            loadTransactions();
            showInfo("Quyết toán thành công", settlement.getTitle() + "\nTổng kết: " + formatCurrency(settlement.getTotalAmount()));
        } catch (SQLException | IllegalArgumentException exception) {
            showError("Không quyết toán được", exception.getMessage());
        }
    }

    @FXML
    private void handleSettleSelectedTransactions() {
        List<TransactionRow> selectedRows = getActiveSelectedRows();
        if (selectedRows.isEmpty()) {
            showError("Chưa chọn giao dịch", "Chọn một hoặc nhiều giao dịch trong bảng để quyết toán.");
            return;
        }

        List<Transaction> transactions = new ArrayList<>();
        for (TransactionRow row : selectedRows) {
            transactions.add(new Transaction(row.getId(), row.getTitle(), Math.abs(row.getAmount()), row.getType(), row.getTransactionDate(), row.getNote()));
        }

        try {
            Settlement settlement = transactionService.createSettlement("Quyết toán " + selectedRows.size() + " giao dịch được chọn", transactions);
            loadSettlements(settlement.getId());
            loadTransactions();
            showInfo("Quyết toán thành công", settlement.getTitle() + "\nTổng kết: " + formatCurrency(settlement.getTotalAmount()));
        } catch (SQLException | IllegalArgumentException exception) {
            showError("Không quyết toán được", exception.getMessage());
        }
    }

    @FXML
    private void handleClearSettlement() {
        settlementListView.getSelectionModel().clearSelection();
        activeSettlement = null;
        activeSettlementTransactionIds = new HashSet<>();
        settlementInfoLabel.setText("Chưa có mốc quyết toán");
        settlementDetailTitleLabel.setText("Chưa chọn kỳ quyết toán");
        settlementDetailMetaLabel.setText("Chọn 1 mục bên dưới để xem chi tiết.");
        settlementDetailTotalLabel.setText("0 ₫");
        settlementTransactionListView.setItems(FXCollections.observableArrayList());
        loadTransactions();
    }

    @FXML
    private void handleDeleteActiveSettlement() {
        if (activeSettlement == null) {
            showError("Chưa chọn kỳ quyết toán", "Chọn 1 kỳ quyết toán để xóa.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Finance Tracker");
        alert.setHeaderText("Xóa kỳ quyết toán đã chọn?");
        alert.setContentText(activeSettlement.getTitle());
        if (alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            transactionService.deleteSettlement(activeSettlement.getId());
            handleClearSettlement();
            loadSettlements(null);
        } catch (SQLException exception) {
            showError("Không xóa được quyết toán", exception.getMessage());
        }
    }

    @FXML
    private void handleExportSettlementCsv() {
        if (activeSettlement == null) {
            showError("Chưa chọn quyết toán", "Chọn duy nhất 1 kỳ quyết toán để xuất CSV.");
            return;
        }

        try {
            List<Transaction> transactions = transactionService.getSettlementTransactions(activeSettlement.getId());
            if (transactions.isEmpty()) {
                showError("Không có dữ liệu", "Kỳ quyết toán đã chọn không có giao dịch để xuất.");
                return;
            }

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Xuất dữ liệu quyết toán");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
            fileChooser.setInitialFileName(buildSettlementCsvFileName(activeSettlement));

            Path selectedPath = null;
            java.io.File selectedFile = fileChooser.showSaveDialog(settlementListView.getScene().getWindow());
            if (selectedFile != null) {
                selectedPath = selectedFile.toPath();
            }
            if (selectedPath == null) {
                return;
            }

            writeSettlementCsv(selectedPath, activeSettlement, transactions);
            showInfo("Xuất CSV thành công", selectedPath.toAbsolutePath().toString());
        } catch (SQLException exception) {
            showError("Không tải được dữ liệu", exception.getMessage());
        } catch (IOException exception) {
            showError("Không ghi được file", exception.getMessage());
        }
    }

    @FXML
    private void handleApplyFilter() {
        loadTransactions();
    }

    @FXML
    private void handleResetFilter() {
        initializeDateFilters();
        loadTransactions();
        selectAllActiveRows();
    }

    @FXML
    private void handleSoftDeleteSelectedTransactions() {
        List<TransactionRow> selectedRows = getActiveSelectedRows();
        if (selectedRows.isEmpty()) {
            showError("Chưa chọn giao dịch", "Chọn ít nhất 1 giao dịch để xóa.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Finance Tracker");
        alert.setHeaderText("Xóa " + selectedRows.size() + " giao dịch đã chọn?");
        alert.setContentText("Dữ liệu vẫn được lưu nhưng sẽ không thể chọn hoặc thao tác nữa.");
        if (alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try {
            List<Integer> ids = new ArrayList<>();
            for (TransactionRow row : selectedRows) {
                ids.add(row.getId());
            }
            transactionService.softDeleteTransactions(ids);
            clearForm();
            loadTransactions();
        } catch (SQLException exception) {
            showError("Không xóa được giao dịch", exception.getMessage());
        }
    }

    private void loadTransactions() {
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();

        if (fromDate == null || toDate == null) {
            showError("Bộ lọc không hợp lệ", "Cần chọn đầy đủ ngày bắt đầu và ngày kết thúc.");
            return;
        }
        if (fromDate.isAfter(toDate)) {
            showError("Bộ lọc không hợp lệ", "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
            return;
        }

        try {
            List<Transaction> transactions = transactionService.getTransactions(fromDate, toDate);
            List<TransactionRow> rows = new ArrayList<>();
            long runningBalance = 0;
            long totalIncome = 0;
            long totalExpense = 0;
            boolean resetApplied = activeSettlement == null;

            for (Transaction transaction : transactions) {
                long signedAmount = transaction.getType() == TransactionType.INCOME
                        ? transaction.getAmount()
                        : -transaction.getAmount();

                if (!resetApplied && compareMarker(transaction.getTransactionDate(), transaction.getId(),
                        activeSettlement.getLastTransactionDate(), activeSettlement.getLastTransactionId()) > 0) {
                    runningBalance = 0;
                    resetApplied = true;
                }

                if (!transaction.isSoftDeleted() && !activeSettlementTransactionIds.contains(transaction.getId())) {
                    runningBalance += signedAmount;
                }
                if (!transaction.isSoftDeleted()) {
                    if (transaction.getType() == TransactionType.INCOME) {
                        totalIncome += transaction.getAmount();
                    } else {
                        totalExpense += transaction.getAmount();
                    }
                }
                rows.add(new TransactionRow(
                        transaction.getId(),
                        transaction.getTransactionDate(),
                        transaction.isSoftDeleted() ? transaction.getTitle() + " (đã xóa)" : transaction.getTitle(),
                        transaction.getType(),
                        transaction.getType().getDisplayName(),
                        signedAmount,
                        transaction.getNote() == null ? "" : transaction.getNote(),
                        activeSettlementTransactionIds.contains(transaction.getId()) ? 0 : runningBalance,
                        transaction.isSoftDeleted()
                ));
            }

            FinanceSummary summary = new FinanceSummary(totalIncome, totalExpense);
            Collections.reverse(rows);
            transactionTable.setItems(FXCollections.observableArrayList(rows));
            clearSoftDeletedSelections();
            incomeValueLabel.setText(formatCurrency(summary.getTotalIncome()));
            expenseValueLabel.setText(formatCurrency(summary.getTotalExpense()));
            balanceValueLabel.setText(formatCurrency(summary.getBalance()));
            transactionCountLabel.setText(countActiveRows(rows) + " giao dịch");
            settlementInfoLabel.setText(activeSettlement == null
                    ? "Chưa có mốc quyết toán"
                    : activeSettlement.getTitle() + " | Tổng: " + formatCurrency(activeSettlement.getTotalAmount()));
        } catch (SQLException | IllegalArgumentException exception) {
            showError("Không tải được dữ liệu", exception.getMessage());
        }
    }

    private void clearForm() {
        transactionTable.getSelectionModel().clearSelection();
        titleField.clear();
        amountField.clear();
        noteArea.clear();
        typeComboBox.setValue(TransactionType.EXPENSE);
        transactionDatePicker.setValue(LocalDate.now());
        resetFormState();
    }

    private void initializeDateFilters() {
        try {
            LocalDate earliestDate = transactionService.getEarliestTransactionDate();
            LocalDate latestDate = transactionService.getLatestTransactionDate();
            if (earliestDate == null || latestDate == null) {
                fromDatePicker.setValue(LocalDate.now().withDayOfMonth(1));
                toDatePicker.setValue(LocalDate.now());
                return;
            }
            fromDatePicker.setValue(earliestDate);
            toDatePicker.setValue(latestDate.isAfter(LocalDate.now()) ? latestDate : LocalDate.now());
        } catch (SQLException exception) {
            fromDatePicker.setValue(LocalDate.now().withDayOfMonth(1));
            toDatePicker.setValue(LocalDate.now());
        }
    }

    private void loadSettlements(Integer settlementIdToSelect) {
        try {
            List<Settlement> settlements = transactionService.getSettlements();
            settlementListView.setItems(FXCollections.observableArrayList(settlements));
            if (settlementIdToSelect != null) {
                for (Settlement settlement : settlements) {
                    if (settlement.getId() == settlementIdToSelect) {
                        settlementListView.getSelectionModel().select(settlement);
                        return;
                    }
                }
            }
            if (activeSettlement == null) {
                settlementDetailTitleLabel.setText("Chưa chọn kỳ quyết toán");
                settlementDetailMetaLabel.setText("Chọn 1 mục bên dưới để xem chi tiết.");
                settlementDetailTotalLabel.setText("0 ₫");
                settlementTransactionListView.setItems(FXCollections.observableArrayList());
            }
        } catch (SQLException exception) {
            showError("Không tải được danh sách quyết toán", exception.getMessage());
        }
    }

    private void handleSettlementSelectionChanged(Settlement settlement) {
        List<Settlement> selectedSettlements = settlementListView.getSelectionModel().getSelectedItems();
        activeSettlement = selectedSettlements.size() == 1 ? settlement : null;
        activeSettlementTransactionIds = new HashSet<>();
        if (selectedSettlements.size() > 1) {
            settlementInfoLabel.setText("Đang chọn " + selectedSettlements.size() + " kỳ quyết toán");
            settlementDetailTitleLabel.setText("Đang chọn nhiều kỳ quyết toán");
            settlementDetailMetaLabel.setText("Bạn có thể xóa nhiều kỳ cùng lúc.");
            settlementDetailTotalLabel.setText("0 ₫");
            settlementTransactionListView.setItems(FXCollections.observableArrayList());
            loadTransactions();
            return;
        }
        if (settlement == null) {
            settlementInfoLabel.setText("Chưa có mốc quyết toán");
            settlementDetailTitleLabel.setText("Chưa chọn kỳ quyết toán");
            settlementDetailMetaLabel.setText("Chọn bên dưới để xem chi tiết.");
            settlementDetailTotalLabel.setText("0 ₫");
            settlementTransactionListView.setItems(FXCollections.observableArrayList());
            loadTransactions();
            return;
        }
        try {
            activeSettlementTransactionIds = transactionService.getSettlementTransactionIds(settlement.getId());
            List<Transaction> settlementTransactions = transactionService.getSettlementTransactions(settlement.getId());
            List<String> items = new ArrayList<>();
            for (Transaction transaction : settlementTransactions) {
                long signedAmount = transaction.getType() == TransactionType.INCOME
                        ? transaction.getAmount()
                        : -transaction.getAmount();
                items.add(transaction.getTransactionDate() + " | " + transaction.getTitle() + " | "
                        + transaction.getType().getDisplayName() + " | " + formatCurrency(signedAmount));
            }
            settlementDetailTitleLabel.setText(settlement.getTitle());
            settlementDetailMetaLabel.setText(
                    settlement.getTransactionCount() + " giao dịch | "
                            + settlement.getStartDate() + " -> " + settlement.getEndDate() + " | "
                            + DATE_TIME_FORMATTER.format(settlement.getCreatedAt())
            );
            settlementDetailTotalLabel.setText(formatCurrency(settlement.getTotalAmount()));
            settlementTransactionListView.setItems(FXCollections.observableArrayList(items));
            loadTransactions();
        } catch (SQLException exception) {
            showError("Không tải được chi tiết quyết toán", exception.getMessage());
        }
    }

    private void handleSelectionChanged() {
        clearSoftDeletedSelections();
        List<TransactionRow> selectedRows = getActiveSelectedRows();
        if (selectedRows.size() != 1) {
            resetFormState();
            if (selectedRows.size() > 1) {
                formModeLabel.setText("Đang chọn " + selectedRows.size() + " giao dịch để quyết toán");
            }
            return;
        }
        populateForm(selectedRows.get(0));
    }

    private void populateForm(TransactionRow row) {
        editingTransactionId = row.getId();
        titleField.setText(row.getTitle());
        amountField.setText(String.valueOf(Math.abs(row.getAmount())));
        noteArea.setText(row.getNote());
        typeComboBox.setValue(row.getType());
        transactionDatePicker.setValue(row.getTransactionDate());
        formModeLabel.setText("Đang sửa giao dịch #" + row.getId());
        addButton.setDisable(true);
        updateButton.setDisable(false);
        deleteButton.setDisable(false);
    }

    private void resetFormState() {
        editingTransactionId = null;
        formModeLabel.setText("Tạo giao dịch mới");
        addButton.setDisable(false);
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    private TransactionRow getSingleSelectedRow() {
        List<TransactionRow> selectedRows = getActiveSelectedRows();
        return selectedRows.size() == 1 ? selectedRows.get(0) : null;
    }

    private List<TransactionRow> getActiveSelectedRows() {
        List<TransactionRow> selectedRows = new ArrayList<>();
        for (TransactionRow row : transactionTable.getSelectionModel().getSelectedItems()) {
            if (!row.isSoftDeleted()) {
                selectedRows.add(row);
            }
        }
        return selectedRows;
    }

    private void selectAllActiveRows() {
        transactionTable.getSelectionModel().clearSelection();
        List<TransactionRow> rows = transactionTable.getItems();
        for (int index = 0; index < rows.size(); index++) {
            if (!rows.get(index).isSoftDeleted()) {
                transactionTable.getSelectionModel().select(index);
            }
        }
    }

    private void clearSoftDeletedSelections() {
        List<TransactionRow> selectedRows = new ArrayList<>(transactionTable.getSelectionModel().getSelectedItems());
        List<TransactionRow> rows = transactionTable.getItems();
        for (TransactionRow row : selectedRows) {
            if (row.isSoftDeleted()) {
                transactionTable.getSelectionModel().clearSelection(rows.indexOf(row));
            }
        }
    }

    private int countActiveRows(List<TransactionRow> rows) {
        int count = 0;
        for (TransactionRow row : rows) {
            if (!row.isSoftDeleted()) {
                count++;
            }
        }
        return count;
    }

    private TableRow<TransactionRow> createTransactionRow() {
        return new TableRow<>() {
            @Override
            protected void updateItem(TransactionRow item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("soft-deleted-row");

                boolean softDeleted = !empty && item != null && item.isSoftDeleted();
                setDisable(softDeleted);
                if (softDeleted) {
                    getStyleClass().add("soft-deleted-row");
                }
            }
        };
    }

    private TransactionFormData readFormData() {
        String title = titleField.getText() == null ? "" : titleField.getText().trim();
        String amountText = amountField.getText() == null ? "" : amountField.getText().trim();
        TransactionType type = typeComboBox.getValue();
        LocalDate transactionDate = transactionDatePicker.getValue();
        String note = noteArea.getText() == null ? "" : noteArea.getText().trim();

        if (title.isEmpty()) {
            showError("Thiếu nội dung", "Nhập tên giao dịch.");
            return null;
        }
        if (amountText.isEmpty()) {
            showError("Thiếu số tiền", "Nhập số tiền giao dịch.");
            return null;
        }
        if (type == null || transactionDate == null) {
            showError("Thiếu thông tin", "Chọn loại giao dịch và ngày giao dịch.");
            return null;
        }

        long amount;
        try {
            amount = Long.parseLong(amountText);
        } catch (NumberFormatException exception) {
            showError("Số tiền không hợp lệ", "Chỉ nhập số nguyên, ví dụ 150000.");
            return null;
        }

        if (amount <= 0) {
            showError("Số tiền không hợp lệ", "Số tiền phải lớn hơn 0.");
            return null;
        }
        return new TransactionFormData(title, amount, type, transactionDate, note);
    }

    private String formatCurrency(long amount) {
        return CURRENCY_FORMAT.format(amount);
    }

    private long calculateNetTotal(List<Transaction> transactions) {
        long total = 0;
        for (Transaction transaction : transactions) {
            total += transaction.getType() == TransactionType.INCOME
                    ? transaction.getAmount()
                    : -transaction.getAmount();
        }
        return total;
    }

    private int compareMarker(LocalDate leftDate, int leftId, LocalDate rightDate, int rightId) {
        int dateCompare = leftDate.compareTo(rightDate);
        if (dateCompare != 0) {
            return dateCompare;
        }
        return Integer.compare(leftId, rightId);
    }

    private String buildSettlementCsvFileName(Settlement settlement) {
        return "quyet-toan-" + settlement.getId() + "-" + settlement.getEndDate() + ".csv";
    }

    private void writeSettlementCsv(Path outputPath, Settlement settlement, List<Transaction> transactions) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath)) {
            writer.write("stt,transaction_date,title,type,amount,note,settlement_date");
            writer.newLine();
            int index = 1;
            for (Transaction transaction : transactions) {
                writer.write(csvCell(String.valueOf(index)));
                writer.write(",");
                writer.write(csvCell(CSV_DATE_FORMATTER.format(transaction.getTransactionDate())));
                writer.write(",");
                writer.write(csvCell(transaction.getTitle()));
                writer.write(",");
                writer.write(csvCell(transaction.getType().getDisplayName()));
                writer.write(",");
                writer.write(csvCell(String.valueOf(transaction.getAmount())));
                writer.write(",");
                writer.write(csvCell(transaction.getNote()));
                writer.write(",");
                writer.write(csvCell(DATE_TIME_FORMATTER.format(settlement.getCreatedAt())));
                writer.newLine();
                index++;
            }
        }
    }

    private String csvCell(String value) {
        String safeValue = value == null ? "" : value;
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }

    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Finance Tracker");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showInfo(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Finance Tracker");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private static final class CurrencyCell extends TableCell<TransactionRow, Long> {
        @Override
        protected void updateItem(Long item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                getStyleClass().removeAll("positive-money", "negative-money");
                return;
            }
            setText(CURRENCY_FORMAT.format(item));
            getStyleClass().removeAll("positive-money", "negative-money");
            getStyleClass().add(item >= 0 ? "positive-money" : "negative-money");
        }
    }

    private static final class TransactionTypeCell extends javafx.scene.control.ListCell<TransactionType> {
        @Override
        protected void updateItem(TransactionType item, boolean empty) {
            super.updateItem(item, empty);
            setText(empty || item == null ? null : item.getDisplayName());
        }
    }

    private static final class SettlementCell extends ListCell<Settlement> {
        @Override
        protected void updateItem(Settlement item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                return;
            }
            setText(item.getTitle() + " | " + CURRENCY_FORMAT.format(item.getTotalAmount()));
        }
    }

    private static final class TransactionFormData {
        private final String title;
        private final long amount;
        private final TransactionType type;
        private final LocalDate transactionDate;
        private final String note;

        private TransactionFormData(String title, long amount, TransactionType type, LocalDate transactionDate, String note) {
            this.title = title;
            this.amount = amount;
            this.type = type;
            this.transactionDate = transactionDate;
            this.note = note;
        }
    }
}
