/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSF/JSFManagedBean.java to edit this template
 */
package org.bhaduri.machh.taskplan;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import org.primefaces.model.DefaultScheduleEvent;
import org.primefaces.model.ScheduleEvent;
import java.util.List;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import javax.naming.NamingException;
import org.farmon.farmondto.TaskPlanDTO;
import org.primefaces.model.ScheduleModel;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.stream.Collectors;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.FarmonDTO;
import org.primefaces.event.SelectEvent;
import org.primefaces.model.LazyScheduleModel;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import org.farmon.farmondto.ExpenseDTO;
import static org.farmon.farmondto.FarmonResponseCodes.DB_DUPLICATE;
import static org.farmon.farmondto.FarmonResponseCodes.DB_NON_EXISTING;
import static org.farmon.farmondto.FarmonResponseCodes.DB_SEVERE;
import static org.farmon.farmondto.FarmonResponseCodes.SUCCESS;
import org.farmon.farmondto.FarmresourceDTO;
import org.farmon.farmondto.LabourCropDTO;
import org.farmon.farmondto.ResAcquireDTO;
import org.farmon.farmondto.ResourceCropDTO;
import org.farmon.farmondto.ShopResDTO;
import org.primefaces.PrimeFaces;

/**
 *
 * @author sb
 */
@Named(value = "openSchedule")
@ViewScoped
public class OpenSchedule implements Serializable {

    private ScheduleModel taskModel;
    private List<ScheduleEvent<?>> tasksForSelectedDate;
    private LocalDateTime selectedDateTime;
    private String selectedDate;
    private float resCropAppliedCost;
    private LocalDate selectedTaskDate;
    private String lastStartDt;
    private String lastEndDt;
    private Map<String, Boolean> markDoneMap = new HashMap<>();
    private Map<String, Boolean> copyMap = new HashMap<>();
    private Map<String, Boolean> deleteMap = new HashMap<>();


    /**
     * Creates a new instance of OpenSchedule
     *
     */
    public OpenSchedule(){
//
//        fillTasksForMonth();
    }
    
    @PostConstruct
    public void init(){        
        taskModel = new LazyScheduleModel() {
            @Override
            public void loadEvents(LocalDateTime start, LocalDateTime end) {
                try {
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                    lastStartDt = start.format(formatter);
                    lastEndDt = end.format(formatter);
                    
                    // Call your working database method
                    fillTasksForMonth(lastStartDt, lastEndDt);
                    
                } catch (Exception e) {
                    e.printStackTrace();
                    FacesContext.getCurrentInstance().addMessage(null, 
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "Could not load tasks."));
                }
            }
        };
    }
    

    private void fillTasksForMonth(String startDate, String endDate) 
            throws NamingException {        
        
        FarmonDTO farmondto= new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
//        taskModel.clear();
        
        farmondto.setReportstartdt(startDate);
        farmondto.setReportenddt(endDate);
        
        farmondto = clientService.callTaskLstBtnDatesService(farmondto);
//        farmondto = clientService.callTaskplanListService(farmondto);
        List<TaskPlanDTO> entries = farmondto.getTaskplanlist();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
        for (TaskPlanDTO entry : entries) {
//            LocalDate localDate = LocalDate.parse(entry.getTaskDt());
            LocalDate localDate = LocalDate.parse(entry.getTaskDt(), formatter);
            LocalDateTime startDateTime = localDate.atStartOfDay();
            LocalDateTime endDateTime = localDate.plusDays(1).atStartOfDay();  // <=== next day midnight

            String styleClass = "applied-flag-no";
            if ("Y".equals(entry.getAppliedFlag())) {
                styleClass = "applied-flag-yes";
            }

            ScheduleEvent<?> evt = DefaultScheduleEvent.builder()
                    .title(entry.getTaskName())
                    .startDate(startDateTime)
                    .endDate(endDateTime)
                    .description(entry.getTaskType())
                    .id(entry.getTaskId())
                    .data(entry.getAppliedFlag())
                    .allDay(true)
                    .styleClass(styleClass) // <-- use your custom class!
                    .textColor("#000000") // <--- Add this line, text colour black in the schedule
                    .build();
            taskModel.addEvent(evt);
        }
    }

    public void onDateSelect(SelectEvent<LocalDateTime> event) {
        LocalDateTime localDateTime = event.getObject();
        selectedDateTime = localDateTime; // add a LocalDateTime field to your bean

        // Use DateTimeFormatter to strictly format date part
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy");
        selectedDate = selectedDateTime.toLocalDate().format(formatter); // add a Date field to your bean if necessary                
        markDoneMap.clear();
        copyMap.clear();
        deleteMap.clear();

    }
    public String onDateConfirm() {
        String redirectUrl = "/secured/taskplan/taskadd?faces-redirect=true&selectedDate=" + selectedDate;
        return redirectUrl;
    }

    public String getFormattedStartDate(ScheduleEvent<?> event) {
        LocalDateTime ldt = event.getStartDate();
        if (ldt == null) {
            return "";
        }
        // Use DateTimeFormatter to strictly format date part
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy");
        
        return ldt.toLocalDate().format(formatter);
    }

    public void onTaskSelect(SelectEvent<ScheduleEvent<?>> selectTask) {
        ScheduleEvent<?> selectedEvent = selectTask.getObject();
// Extract LocalDate from selected event
        selectedTaskDate = selectedEvent.getStartDate().toLocalDate();
        // Clear any leftover checkbox selections from a previous dialog open
        markDoneMap.clear();
        copyMap.clear();
        deleteMap.clear();
        // Find all events that occur on this date and Populate tasksForSelectedDate
        filterTasksForSelectedDate();
//        tasksForSelectedDate = taskModel.getEvents().stream()
//                .filter(evt -> evt.getStartDate().toLocalDate().isEqual(selectedTaskDate))
//                .sorted(Comparator.comparing(ScheduleEvent::getTitle, Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER)))
//                .collect(Collectors.toList());
    }
    
    private void filterTasksForSelectedDate() {
        if (selectedTaskDate == null || taskModel == null) {
            tasksForSelectedDate = new ArrayList<>();
            return;
        }

        tasksForSelectedDate = taskModel.getEvents().stream()
                .filter(evt -> evt.getStartDate() != null
                && evt.getStartDate().toLocalDate().isEqual(selectedTaskDate))
                .sorted(Comparator.comparing(ScheduleEvent::getTitle,
                        Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER)))
                .collect(Collectors.toList());
    }

    private void reloadTasksForSelectedDate() {
        try {
            if (lastStartDt != null && lastEndDt != null) {
                taskModel.clear(); // Prevent duplicate events before refilling
                fillTasksForMonth(lastStartDt, lastEndDt);
            }
            filterTasksForSelectedDate();
        } catch (Exception e) {
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "Could not refresh tasks."));
        }
    }
//    public String submitTask(ScheduleEvent<?> event) {
//        String taskid = event.getId();
//        System.out.printf("Taskid: %s", taskid);
//        String redirectUrl = "/secured/taskplan/taskapply?faces-redirect=true&selectedTask=" + event.getId();
//        return redirectUrl;
//    }
    private List<String> getSelectedTaskIds(Map<String, Boolean> selectionMap) {
        List<String> selectedIds = new ArrayList<>();
        if (tasksForSelectedDate == null || selectionMap == null) {
            return selectedIds;
        }

        for (int i = 0; i < tasksForSelectedDate.size(); i++) {
            ScheduleEvent<?> event = tasksForSelectedDate.get(i);
            String taskId = event.getId();

            if (Boolean.TRUE.equals(selectionMap.get(taskId))) {
                // 'i' is the 0-based row index in tasksForSelectedDate if you need it
                System.out.printf("Selected index: %d, Taskid: %s%n", i, taskId);
                selectedIds.add(taskId);
            }
        }
        return selectedIds;
    }

    public String submitSelectedTasks() {
        
        List<String> selectedIds = getSelectedTaskIds(markDoneMap);
//        String redirectUrl = "/secured/taskplan/openschedule?faces-redirect=true";
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
//        f.getExternalContext().getFlash().setKeepMessages(true);
        int successCount = 0;
        int failCount = 0;
        if (selectedIds.isEmpty()) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO,
                    "Failure", "Please select at least one task to mark done.");
            f.addMessage(null, message);
            f.validationFailed(); // Keeps the dialog open
            return null;
        } else {            
            for (int i = 0; i < selectedIds.size(); i++) {
                String navOutcome = saveTask(selectedIds.get(i));
                if ("SUCCESS".equals(navOutcome)) {
                    successCount++;
                } else if (navOutcome != null && navOutcome.startsWith("/")) {
                    // Preserve the error message across the redirect to taskedit
                    f.getExternalContext().getFlash().setKeepMessages(true);
                    f.getExternalContext().getFlash().setRedirect(true);
                    markDoneMap.clear();
                    deleteMap.clear();
                    copyMap.clear();
                    return navOutcome; // Immediately redirects to taskedit for this task
                } else {
                    // "ERROR" (or unexpected null) — error message is already queued in FacesContext
                    failCount++;                   
                }
            }
        }
        // 1. Clear the checkbox map so old ticks do not linger        
        markDoneMap.clear();
        deleteMap.clear();
        copyMap.clear();
        if (successCount > 0) {
            reloadTasksForSelectedDate();
            PrimeFaces.current().executeScript("PF('myschedule').update();");
            if (failCount == 0) {
                f.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Success", successCount + " task(s) applied successfully."));
            } else {
                f.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Partial Success",
                        successCount + " of " + selectedIds.size() + " task(s) applied. Check the error(s) above."));
            }
        } else {
            // Every selected task failed — keep dialog open showing errors and skip schedule reload
            f.validationFailed();
        }
        return null;
    }
    public String editTask(ScheduleEvent<?> event) {
        String taskid = event.getId();
        System.out.printf("Taskid: %s", taskid);
        String redirectUrl = "/secured/taskplan/taskedit?faces-redirect=true&selectedTask=" + event.getId();
        return redirectUrl;

    }

    public String viewTask(ScheduleEvent<?> event) {
        String taskid = event.getId();
        System.out.printf("Taskid: %s", taskid);
        String redirectUrl = "/secured/taskplan/taskview?faces-redirect=true&selectedTask=" + event.getId();
        return redirectUrl;
    }
    
    public String copySelectedTasks() {
        List<String> selectedIds = getSelectedTaskIds(copyMap);
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        
        if (selectedIds.isEmpty()) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO,
                    "Failure", "Please select at least one task to copy.");
            f.addMessage(null, message);
            f.validationFailed(); // Keeps the dialog open
            return null;
        } 
        String joinedIds = String.join(",", selectedIds);
        return "/secured/taskplan/taskcopy?faces-redirect=true&selectedTask=" + joinedIds;
    }
    public String deleteSelectedTasks() {
        
        List<String> selectedIds = getSelectedTaskIds(deleteMap);
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        int successCount = 0;
        int failCount = 0;
        if (selectedIds.isEmpty()) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO,
                    "Failure", "Please select at least one task to delete.");
            f.addMessage(null, message);
            f.validationFailed(); // Keeps the dialog open
            return null;
        } else {            
            for (int i = 0; i < selectedIds.size(); i++) {
                String navOutcome = deleteTask(selectedIds.get(i));
                if ("SUCCESS".equals(navOutcome)) {
                    successCount++;
                } else {
                    // "ERROR" (or unexpected null) — error message is already queued in FacesContext
                    failCount++;                   
                }
            }
        }
        // 1. Clear the checkbox map so old ticks do not linger        
        markDoneMap.clear();
        deleteMap.clear();
        copyMap.clear();
        if (successCount > 0) {
            reloadTasksForSelectedDate();
            if (failCount == 0) {
                f.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Success", successCount + " task(s) deleted successfully."));
            } else {
                f.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Partial Success",
                        successCount + " of " + selectedIds.size() + " task(s) deleted. Check the error(s) above."));
            }
        } else {
            // Every selected task deletion failed — keep dialog open showing errors and skip schedule reload
            f.validationFailed();
        }
        return null;
    }
//    public String deleteTask(ScheduleEvent<?> event) {
//        String taskid = event.getId();
//        System.out.printf("Taskid: %s", taskid);
//        String redirectUrl = "/secured/taskplan/taskdelete?faces-redirect=true&selectedTask=" + event.getId();
//        return redirectUrl;
//    }

    public String saveTask(String selectedTask) {
        String redirectUrl = "/secured/taskplan/openschedule?faces-redirect=true";
        
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
//        f.getExternalContext().getFlash().setKeepMessages(true);
        
        FarmonDTO farmondto= new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        int sqlFlag = 0;
        
        //Fetching taskplan record
        TaskPlanDTO taskplanRec = new TaskPlanDTO();
        taskplanRec.setTaskId(selectedTask);
        farmondto.setTaskplanrec(taskplanRec);
        
        farmondto = clientService.callTaskplanIdService(farmondto);
        taskplanRec = farmondto.getTaskplanrec();
        
        
        
        if (taskplanRec.getTaskType().equals("RES")) {
            FarmresourceDTO resourceRec = new FarmresourceDTO();
            resourceRec.setResourceId(taskplanRec.getResourceId());
            farmondto.setFarmresourcerec(resourceRec);
            farmondto = clientService.callResnameForIdService(farmondto);
            String amount = resourceRec.getAvailableAmt();
            resourceRec = farmondto.getFarmresourcerec();
//            resname = resourceRec.getResourceName();
            
//            unit = resourceRec.getUnit();
            
            float remainingAmt = Float.parseFloat(resourceRec.getAvailableAmt()) - 
                    Float.parseFloat(taskplanRec.getAppliedAmount());
            if (remainingAmt == 0) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                        "Stored resource would be finished after this application.");
                f.addMessage(null, message);
            }
            if (remainingAmt < 0) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure.",
                        "Stored resource is less than applied resource.");
                f.addMessage(null, message);
                return "/secured/taskplan/taskedit?faces-redirect=true&selectedTask=" + selectedTask;
            }
            //checking if task applied date is before the resacqdate
            ResAcquireDTO resacqfores = new ResAcquireDTO();
            resacqfores.setResoureId(taskplanRec.getResourceId());
            farmondto.setResacqrec(resacqfores);
            farmondto = clientService.callResacqPerResService(farmondto);
            
            String dateStrTask = taskplanRec.getTaskDt();
            String dateStrResacq = farmondto.getResacqrec().getAcquireDate();
            
            LocalDate dateTask = LocalDate.parse(dateStrTask);
            LocalDate dateAcq = LocalDate.parse(dateStrResacq);
            
            if (dateTask.isBefore(dateAcq)) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure.",
                        "Resource cannot be applied before aquisition date.");
                f.addMessage(null, message);
                return "/secured/taskplan/taskedit?faces-redirect=true&selectedTask=" + selectedTask;
            }
            //resourcecrop record construction
            ResourceCropDTO resourceCrop = new ResourceCropDTO();
            farmondto.setResourceCropDTO(resourceCrop);
            farmondto = clientService.callMaxRescropIdService(farmondto);
            int applicationid = Integer.parseInt(farmondto.getResourceCropDTO().getApplicationId());

            if (applicationid == 0) {
                resourceCrop.setApplicationId("1");
            } else {
                resourceCrop.setApplicationId(String.valueOf(applicationid + 1));
            }
            resourceCrop.setHarvestId(taskplanRec.getHarvestId());
            resourceCrop.setResourceId(taskplanRec.getResourceId());
            resourceCrop.setAppliedAmount(taskplanRec.getAppliedAmount());
            
            //shopresource record construction and update
            resCropAppliedCost = 0;
            String shopResupdate = calcShopResAmt(taskplanRec.getAppliedAmount(), 
                    taskplanRec.getResourceId());
            if (shopResupdate.equals("OK")) {
                resourceCrop.setAppliedAmtCost((String.format("%.2f", resCropAppliedCost)));
            } else {
                resourceCrop.setAppliedAmtCost(null);
            }
            resourceCrop.setApplicationDt(taskplanRec.getTaskDt());
            
            //farmresource record construction
//            FarmresourceDTO resourceRec = new FarmresourceDTO();
            resourceRec.setResourceId(taskplanRec.getResourceId());
            farmondto.setFarmresourcerec(resourceRec);
            farmondto = clientService.callResnameForIdService(farmondto);
            resourceRec = farmondto.getFarmresourcerec();
            resourceRec.setAvailableAmt(String.format("%.2f", remainingAmt));
            
            //taskplan record construction for update
            taskplanRec.setAppliedFlag("Y");
            
            //################Addition and update started####################################
            farmondto.setResourceCropDTO(resourceCrop);
            farmondto = clientService.callAddResCropService(farmondto);
            int rescropres = farmondto.getResponses().getFarmon_ADD_RES();
            
            if (rescropres != SUCCESS) {                
                if (rescropres == DB_DUPLICATE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                             "Resource already applied with this application ID=" + resourceCrop.getApplicationId());
                    f.addMessage(null, message);
                }
                if (rescropres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                             "Failure on applying task");
                    f.addMessage(null, message);
                }
                return "ERROR";
            }
            
            
            farmondto.setFarmresourcerec(resourceRec);
            farmondto = clientService.callEditFarmresService(farmondto);
            int resres = farmondto.getResponses().getFarmon_EDIT_RES();
            if (resres != SUCCESS) {
                if (resres == DB_NON_EXISTING) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "Resource record does not exist");
                    f.addMessage(null, message);
                }
                if (resres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "Failure on resource update");
                    f.addMessage(null, message);
                }
                farmondto.setResourceCropDTO(resourceCrop);
                farmondto = clientService.callDelResCropService(farmondto);
                int delres = farmondto.getResponses().getFarmon_DEL_RES();
                if (delres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                            "resourcecrop record could not be deleted");
                    f.addMessage(null, message);
                }
                return "ERROR";
            }
            
            
            farmondto.setTaskplanrec(taskplanRec);
            farmondto = clientService.callEditTaskplanService(farmondto);
            int taskres = farmondto.getResponses().getFarmon_EDIT_RES();
            if (taskres != SUCCESS) {
                if (taskres == DB_NON_EXISTING) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "Taskplan record does not exist");
                    f.addMessage(null, message);
                }
                if (taskres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "Failure on taskplan update");
                    f.addMessage(null, message);
                }
                farmondto.setResourceCropDTO(resourceCrop);
                farmondto = clientService.callDelResCropService(farmondto);
                int delres = farmondto.getResponses().getFarmon_DEL_RES();
                if (delres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                            "resourcecrop record could not be deleted");
                    f.addMessage(null, message);
                }
                //rollback changes in farmresource
                resourceRec.setAvailableAmt(amount);
                farmondto.setFarmresourcerec(resourceRec);
                farmondto = clientService.callEditFarmresService(farmondto);
                int editfarmres = farmondto.getResponses().getFarmon_EDIT_RES();
                if (editfarmres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                            "farmresource record could not be updated");
                    f.addMessage(null, message);
                }
                return "ERROR";
            }          
        }
        
        if (taskplanRec.getTaskType().equals("LABHRVST")) {            
            //        contruction of labourcrop record
            String comments = taskplanRec.getComments();
            LabourCropDTO labCropRec = new LabourCropDTO();
            farmondto.setLabcroprecord(labCropRec);
            farmondto = clientService.callMaxLabcropIdService(farmondto);
            int applicationid = Integer.parseInt(farmondto.getLabcroprecord()
                    .getApplicationId());
            if (applicationid == 0) {
                labCropRec.setApplicationId("1");
            } else {
                labCropRec.setApplicationId(String.valueOf(applicationid + 1));
            }
            labCropRec.setHarvestId(taskplanRec.getHarvestId());
            labCropRec.setApplicationDate(taskplanRec.getTaskDt());
            
//        contruction of expense record
            ExpenseDTO expenseRec = new ExpenseDTO();
            farmondto.setExpenserec(expenseRec);
            farmondto = clientService.callMaxExpIdService(farmondto);
            int expenseid = Integer.parseInt(farmondto.getExpenserec().getExpenseId());
            if (expenseid == 0) {
                expenseRec.setExpenseId("1");
            } else {
                expenseRec.setExpenseId(String.valueOf(expenseid + 1));
            }
            expenseRec.setDate(taskplanRec.getTaskDt());
            expenseRec.setExpenseType("LABHRVST");
            expenseRec.setExpenseRefId(labCropRec.getApplicationId()); //######labourcrop app id
            expenseRec.setExpenditure(taskplanRec.getAppliedAmtCost());
            expenseRec.setCommString(comments);
            
            //taskplan record construction for update
            taskplanRec.setAppliedFlag("Y");
            
            //################Addition and update started####################################
            farmondto.setLabcroprecord(labCropRec);
            farmondto = clientService.callAddLabcropService(farmondto);
            int labourapply = farmondto.getResponses().getFarmon_ADD_RES();
            if (labourapply != SUCCESS) {
                if (labourapply == DB_DUPLICATE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "Duplicate record error for labourapply");
                    f.addMessage(null, message);
                }
                if (labourapply == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "Failure on insert in labourapply");
                    f.addMessage(null, message);
                }
                return "ERROR";
            }

            farmondto.setExpenserec(expenseRec);
            farmondto = clientService.callAddExpService(farmondto);
            int expres = farmondto.getResponses().getFarmon_ADD_RES();
            if (expres != SUCCESS) {
                if (expres == DB_DUPLICATE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO,
                            "Failure", "Duplicate record error for expense table");
                    f.addMessage(null, message);
                }
                if (expres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO,
                            "Failure", "Failure on insert in expense table");
                    f.addMessage(null, message);
                }
                farmondto.setLabcroprecord(labCropRec);
                farmondto = clientService.callDelLabcropService(farmondto);
                int dellab = farmondto.getResponses().getFarmon_DEL_RES();
                if (dellab == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "labourcrop record could not be deleted");
                    f.addMessage(null, message);
                }
                return "ERROR";
            }

            farmondto.setTaskplanrec(taskplanRec);
            farmondto = clientService.callEditTaskplanService(farmondto);
            int taskres = farmondto.getResponses().getFarmon_EDIT_RES();
            if (taskres != SUCCESS) {
                if (taskres == DB_NON_EXISTING) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "Taskplan record does not exist");
                    f.addMessage(null, message);
                }
                if (taskres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO,
                            "Failure", "Failure in update of Taskplan table");
                    f.addMessage(null, message);
                }
                farmondto.setLabcroprecord(labCropRec);
                farmondto = clientService.callDelLabcropService(farmondto);
                int dellab = farmondto.getResponses().getFarmon_DEL_RES();
                if (dellab == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "labourcrop record could not be deleted");
                    f.addMessage(null, message);
                }
                farmondto.setExpenserec(expenseRec);
                farmondto = clientService.callDelExpService(farmondto);
                int delexp = farmondto.getResponses().getFarmon_EDIT_RES();
                if (delexp == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "expense record could not be deleted");
                    f.addMessage(null, message);
                }
                return "ERROR";
            }
        }

        if (taskplanRec.getTaskType().equals("LAB")) {
            //taskplan record construction for update
            taskplanRec.setAppliedFlag("Y");
            farmondto.setTaskplanrec(taskplanRec);
            farmondto = clientService.callEditTaskplanService(farmondto);
            int taskres = farmondto.getResponses().getFarmon_EDIT_RES();
            if (taskres != SUCCESS) {
                if (taskres == DB_NON_EXISTING) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "Taskplan record does not exist");
                    f.addMessage(null, message);
                }
                if (taskres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO,
                            "Failure", "Failure in update of Taskplan table");
                    f.addMessage(null, message);
                }
                return "ERROR";
            }
        }
        return "SUCCESS";
    }
    
    public String calcShopResAmt(String quantityApplied, String resId) 
            {
        FarmonDTO farmondto= new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        String redirectUrl = "/secured/taskplan/openschedule?faces-redirect=true";
        
        ShopResDTO shopResRec = new ShopResDTO();
        shopResRec.setResourceId(resId);
        farmondto.setShopresrec(shopResRec);
        farmondto = clientService.callNonZeroStockShopResService(farmondto);
        List<ShopResDTO> shopResListResid = farmondto.getShopreslist();

//        ShopResDTO shopResRec = new ShopResDTO();
        float appliedQuantity = Float.parseFloat(quantityApplied);
        for (int i = 0; i < shopResListResid.size(); i++) {
            shopResRec.setId(shopResListResid.get(i).getId());
            shopResRec.setRate(shopResListResid.get(i).getRate());
            shopResRec.setResRateDate(shopResListResid.get(i).getResRateDate());
            shopResRec.setResourceId(shopResListResid.get(i).getResourceId());
            shopResRec.setShopId(shopResListResid.get(i).getShopId());
            float shopResStock = Float.parseFloat(shopResListResid.get(i).getStockPerRate());
            float shopResRate = Float.parseFloat(shopResListResid.get(i).getRate());
            if (appliedQuantity <= shopResStock) {
                //in this case the applied resource is deducted from the stock(consumed
                //from the stock completely and stock is not more than 0, hence break from this loop.
                shopResStock = shopResStock - appliedQuantity;                
                resCropAppliedCost = resCropAppliedCost + (appliedQuantity * shopResRate);                
                shopResRec.setStockPerRate(String.format("%.2f", shopResStock));
                appliedQuantity = 0;
                
                farmondto.setShopresrec(shopResRec);
                farmondto = clientService.callEditShopresService(farmondto);
                int shopres = farmondto.getResponses().getFarmon_EDIT_RES();
                if (shopres != SUCCESS) {
                    resCropAppliedCost = 0;
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                            "shopresource record could not be updated");
                    f.addMessage(null, message);
                    return redirectUrl;
                }                
                break;
            }
            if (appliedQuantity  > shopResStock) {
                resCropAppliedCost = resCropAppliedCost + (shopResStock * shopResRate);
                appliedQuantity = appliedQuantity - shopResStock;
                shopResStock = 0;
                shopResRec.setStockPerRate(String.format("%.2f", shopResStock));
            }
            farmondto.setShopresrec(shopResRec);
            farmondto = clientService.callEditShopresService(farmondto);
            int shopres = farmondto.getResponses().getFarmon_EDIT_RES();
            if (shopres != SUCCESS) {
                resCropAppliedCost = 0;
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                        "shopresource record could not be updated");
                f.addMessage(null, message);
                return redirectUrl;
            }
        }
        return "OK";
    }
    
    public String deleteTask(String deleteId) {
                
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        
        FarmonDTO farmondto= new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        TaskPlanDTO taskplanRec = new TaskPlanDTO();
        taskplanRec.setTaskId(deleteId);
        farmondto.setTaskplanrec(taskplanRec);        
        farmondto = clientService.callDeleteTaskplanService(farmondto);
        
        int response = farmondto.getResponses().getFarmon_DEL_RES();
        if (response != SUCCESS) {
            if (response == DB_NON_EXISTING) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                         "Task does not exist.");
                f.addMessage(null, message);
            }
            if (response == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                         "Failure on deleting task");
                f.addMessage(null, message);
            }
            return "ERROR";
        }
        return "SUCCESS";
        
    }
    public ScheduleModel getTaskModel() {
        return taskModel;
    }

    public void setTaskModel(ScheduleModel taskModel) {
        this.taskModel = taskModel;
    }

    public List<ScheduleEvent<?>> getTasksForSelectedDate() {
        return tasksForSelectedDate;
    }

    public void setTasksForSelectedDate(List<ScheduleEvent<?>> tasksForSelectedDate) {
        this.tasksForSelectedDate = tasksForSelectedDate;
    }

    public String getSelectedDate() {
        return selectedDate;
    }

    public void setSelectedDate(String selectedDate) {
        this.selectedDate = selectedDate;
    }

    public LocalDateTime getSelectedDateTime() {
        return selectedDateTime;
    }

    public void setSelectedDateTime(LocalDateTime selectedDateTime) {
        this.selectedDateTime = selectedDateTime;
    }
    
    public Map<String, Boolean> getMarkDoneMap() {
        return markDoneMap;
    }

    public void setMarkDoneMap(Map<String, Boolean> markDoneMap) {
        this.markDoneMap = markDoneMap;
    }

    public Map<String, Boolean> getCopyMap() {
        return copyMap;
    }

    public void setCopyMap(Map<String, Boolean> copyMap) {
        this.copyMap = copyMap;
    }

    public Map<String, Boolean> getDeleteMap() {
        return deleteMap;
    }

    public void setDeleteMap(Map<String, Boolean> deleteMap) {
        this.deleteMap = deleteMap;
    }

    public float getResCropAppliedCost() {
        return resCropAppliedCost;
    }

    public void setResCropAppliedCost(float resCropAppliedCost) {
        this.resCropAppliedCost = resCropAppliedCost;
    }

    public LocalDate getSelectedTaskDate() {
        return selectedTaskDate;
    }

    public void setSelectedTaskDate(LocalDate selectedTaskDate) {
        this.selectedTaskDate = selectedTaskDate;
    }

    public String getLastStartDt() {
        return lastStartDt;
    }

    public void setLastStartDt(String lastStartDt) {
        this.lastStartDt = lastStartDt;
    }

    public String getLastEndDt() {
        return lastEndDt;
    }

    public void setLastEndDt(String lastEndDt) {
        this.lastEndDt = lastEndDt;
    }
    
    
}
