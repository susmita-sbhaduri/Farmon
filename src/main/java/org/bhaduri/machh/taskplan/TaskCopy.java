/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSF/JSFManagedBean.java to edit this template
 */
package org.bhaduri.machh.taskplan;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.FarmonDTO;
import static org.farmon.farmondto.FarmonResponseCodes.DB_DUPLICATE;
import static org.farmon.farmondto.FarmonResponseCodes.DB_SEVERE;
import static org.farmon.farmondto.FarmonResponseCodes.SUCCESS;
import org.farmon.farmondto.TaskPlanDTO;

/**
 *
 * @author sb
 */
@Named(value = "taskCopy")
@ViewScoped
public class TaskCopy implements Serializable {
    private String selectedTask;    
    private Date taskDt;
    TaskPlanDTO taskRecord;
    private List<String> selectedTaskIds = new ArrayList<>();    
    /**
     * Creates a new instance of TaskCopy
     */
    public TaskCopy() {
    }
    public void fillValues() throws ParseException {
        selectedTaskIds = new ArrayList<>();        

        if (selectedTask == null || selectedTask.trim().isEmpty()) {
            return;
        }
        
        // Split "12,15,19" into ["12", "15", "19"]
        selectedTaskIds = Arrays.stream(selectedTask.split(","))
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .collect(Collectors.toList());

    }
    public String saveTaskLoop(){
        String redirectUrl = "/secured/taskplan/openschedule?faces-redirect=true";
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        if (taskDt == null) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Task date is mandatory.");
            f.addMessage(null, message);
            return null;
        }
        int successCount = 0;
        int failCount = 0;
        for (String id : selectedTaskIds) {
            String navOutcome = saveTask(id);
            if ("SUCCESS".equals(navOutcome)) {
                successCount++;
            } else {
                // "ERROR" (or unexpected null) — error message is already queued in FacesContext
                failCount++;
            }
        }
        if (successCount > 0) {
            f.getExternalContext().getFlash().setKeepMessages(true);
            f.getExternalContext().getFlash().setRedirect(true);
            if (failCount == 0) {
                f.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Success", successCount + " task(s) copied successfully."));
            } else {
                f.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                        "Partial Success",
                        successCount + " of " + selectedTaskIds.size() + " task(s) copied. Check the error(s) above."));
            }
        }
        return redirectUrl;
    }
    public String saveTask(String taskId) {        
//        String redirectUrl = "/secured/taskplan/openschedule?faces-redirect=true";
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        FarmonDTO farmondto= new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        
        taskRecord = new TaskPlanDTO();
        taskRecord.setTaskId(taskId);
        farmondto.setTaskplanrec(taskRecord);        
        farmondto = clientService.callTaskplanIdService(farmondto);
        taskRecord = farmondto.getTaskplanrec();
        
        
        TaskPlanDTO taskplanRec = new TaskPlanDTO();
        farmondto.setTaskplanrec(taskplanRec);
        farmondto = clientService.callMaxTaskplanIdService(farmondto);
        
        int taskid = Integer.parseInt(farmondto.getTaskplanrec().getTaskId());
        if (taskid == 0) {
            taskplanRec.setTaskId(String.valueOf("1"));
        } else {
            taskplanRec.setTaskId(String.valueOf(taskid + 1));
        }
        taskplanRec.setTaskName(taskRecord.getTaskName());
        taskplanRec.setHarvestId(taskRecord.getHarvestId());
        if (taskRecord.getTaskType().equals("RES")) {
            taskplanRec.setTaskType("RES");
            taskplanRec.setResourceId(taskRecord.getResourceId());
            taskplanRec.setAppliedAmount(taskRecord.getAppliedAmount());
            taskplanRec.setAppliedAmtCost(null);
            taskplanRec.setComments(null);
        }
        if (taskRecord.getTaskType().equals("LAB")) {
            taskplanRec.setTaskType("LAB");
            taskplanRec.setResourceId(null);
            taskplanRec.setAppliedAmount(null);
            taskplanRec.setAppliedAmtCost(null);
            taskplanRec.setComments(taskRecord.getComments());
        }
        if (taskRecord.getTaskType().equals("LABHRVST")) {
            taskplanRec.setTaskType("LABHRVST");
            taskplanRec.setResourceId(null);
            taskplanRec.setAppliedAmount(null);
            taskplanRec.setAppliedAmtCost(taskRecord.getAppliedAmtCost());
            taskplanRec.setComments(taskRecord.getComments());
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        taskplanRec.setTaskDt(sdf.format(taskDt));
        taskplanRec.setAppliedFlag(null);
        
        farmondto.setTaskplanrec(taskplanRec);
        farmondto = clientService.callAddTaskplanService(farmondto);
        int response = farmondto.getResponses().getFarmon_ADD_RES();
        if (response != SUCCESS) {
            if (response == DB_DUPLICATE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                         "Task exists already.");
                f.addMessage(null, message);
            }
            if (response == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                         "Failure on adding task");
                f.addMessage(null, message);
            }
            return "ERROR";
        }
//        return redirectUrl;
        return "SUCCESS";
    }
    public String getSelectedTask() {
        return selectedTask;
    }

    public void setSelectedTask(String selectedTask) {
        this.selectedTask = selectedTask;
    }

    public Date getTaskDt() {
        return taskDt;
    }

    public void setTaskDt(Date taskDt) {
        this.taskDt = taskDt;
    }

    public TaskPlanDTO getTaskRecord() {
        return taskRecord;
    }

    public void setTaskRecord(TaskPlanDTO taskRecord) {
        this.taskRecord = taskRecord;
    }

    public List<String> getSelectedTaskIds() {
        return selectedTaskIds;
    }

    public void setSelectedTaskIds(List<String> selectedTaskIds) {
        this.selectedTaskIds = selectedTaskIds;
    }

}
