/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSF/JSFManagedBean.java to edit this template
 */
package org.bhaduri.machh.reports;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.AllExpenseReportDTO;
import org.farmon.farmondto.FarmonDTO;
import org.farmon.farmondto.HarvestDTO;
import org.farmon.farmondto.LabourCropDTO;
import org.farmon.farmondto.ResourceCropDTO;
import org.farmon.farmondto.SalesDTO;

/**
 *
 * @author sb
 */
@Named(value = "hrvstPnlReport")
@ViewScoped
public class HrvstPnlReport implements Serializable {
    
    
    List<AllExpenseReportDTO> pandlList;
    private String startDt;
    private String endDt;
    private String harvestId;
    private String harvestName;
    private String siteName;
    /**
     * Creates a new instance of HrvstPnlReport
     */
    public HrvstPnlReport() {
    }
    public String fillValues(){
        String redirectUrl = "/secured/reports/harvestrpts?faces-redirect=true";
        pandlList = new ArrayList<>();
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        HarvestDTO harvestRecord = new HarvestDTO();
        harvestRecord.setHarvestid(harvestId);
        farmondto.setHarvestrecord(harvestRecord);
        farmondto = clientService.callHarvestRecService(farmondto);
        harvestRecord = farmondto.getHarvestrecord();
        harvestName = harvestRecord.getHarvestName();
        siteName = harvestRecord.getSiteName();
        
        farmondto.setReportstartdt(startDt);
        farmondto.setReportenddt(endDt);
        ResourceCropDTO rescroprec = new ResourceCropDTO();
        rescroprec.setHarvestId(harvestId);
        farmondto.setResourceCropDTO(rescroprec);
        farmondto = clientService.callResCropPerHarDtService(farmondto);
        
        List<ResourceCropDTO> rescrops = farmondto.getRescroplist();  
        rescrops.sort((Comparator.comparing(ResourceCropDTO::getApplicationDt)));
        
       
        
        AllExpenseReportDTO record = new AllExpenseReportDTO();
        float totalcost = 0;
        for (int i = 0; i < rescrops.size(); i++) {
            record.setExpenseCategory("Resource");
            record.setExpenseName(rescrops.get(i).getResourceName());
            record.setDate(rescrops.get(i).getApplicationDt());
            record.setCost(rescrops.get(i).getAppliedAmtCost());
            pandlList.add(record);
            totalcost = totalcost + Float.parseFloat(rescrops.get(i).getAppliedAmtCost());
            record = new AllExpenseReportDTO();
        }
        
        farmondto.setReportstartdt(startDt);
        farmondto.setReportenddt(endDt);
        LabourCropDTO labcroprec = new LabourCropDTO();
        labcroprec.setHarvestId(harvestId);
        farmondto.setLabcroprecord(labcroprec);
        farmondto = clientService.callLabCropDtlsHarDtService(farmondto);
        List<LabourCropDTO> labcrops = farmondto.getLabcroplist();
        
        labcrops.sort((Comparator.comparing(LabourCropDTO::getApplicationDate)));
        for (int i = 0; i < labcrops.size(); i++) {
            record.setExpenseCategory("Labour");
            record.setExpenseName(labcrops.get(i).getExpenseComments());
            record.setDate(labcrops.get(i).getApplicationDate());
            record.setCost(labcrops.get(i).getAppliedAmount());
            pandlList.add(record);
            totalcost = totalcost + Float.parseFloat(labcrops.get(i).getAppliedAmount());
            record = new AllExpenseReportDTO();
        }
        record.setExpenseCategory("Total Expense");
        record.setExpenseName("");
        record.setDate("");
        record.setCost(String.format("%.2f",totalcost));
        pandlList.add(record);
        
        SalesDTO salesrec = new SalesDTO();
        salesrec.setHarvestId(harvestId);
        farmondto.setSalesrec(salesrec);
        farmondto = clientService.callSalesForHarDtService(farmondto);
        List<SalesDTO> salesrecs = farmondto.getSaleslist();
        if ((rescrops.isEmpty() || rescrops == null)&&
                (labcrops.isEmpty() || labcrops == null)&&
                (salesrecs.isEmpty() || salesrecs == null)) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                    "No expense and sales details found for this harvest and date range.");
            f.addMessage(null, message);
            return redirectUrl;
        } 
        
        salesrecs.sort((Comparator.comparing(SalesDTO::getSalesDate)));              
        record = new AllExpenseReportDTO();
        float totalsales = 0;
        for (int i = 0; i < salesrecs.size(); i++) {
            record.setExpenseCategory("Sales");
            record.setExpenseName(salesrecs.get(i).getProductname());
            record.setDate(salesrecs.get(i).getSalesDate());
            record.setCost(salesrecs.get(i).getTotalSales());
            pandlList.add(record);
            totalsales = totalsales + Float.parseFloat(salesrecs.get(i).getTotalSales());
            record = new AllExpenseReportDTO();
        }
        record.setExpenseCategory("Total Sales");
        record.setExpenseName("");
        record.setDate("");
        record.setCost(String.format("%.2f",totalsales));
        pandlList.add(record);
        
        record = new AllExpenseReportDTO();
        float pnl = totalcost+totalsales;
        record.setExpenseCategory("Total Profit/Loss");
        record.setExpenseName("");
        record.setDate("");
        record.setCost(String.format("%.2f",pnl));
        pandlList.add(record);
        return null;
    }

    public List<AllExpenseReportDTO> getPandlList() {
        return pandlList;
    }

    public void setPandlList(List<AllExpenseReportDTO> pandlList) {
        this.pandlList = pandlList;
    }

    public String getStartDt() {
        return startDt;
    }

    public void setStartDt(String startDt) {
        this.startDt = startDt;
    }

    public String getEndDt() {
        return endDt;
    }

    public void setEndDt(String endDt) {
        this.endDt = endDt;
    }

    public String getHarvestId() {
        return harvestId;
    }

    public void setHarvestId(String harvestId) {
        this.harvestId = harvestId;
    }

    public String getHarvestName() {
        return harvestName;
    }

    public void setHarvestName(String harvestName) {
        this.harvestName = harvestName;
    }

    public String getSiteName() {
        return siteName;
    }

    public void setSiteName(String siteName) {
        this.siteName = siteName;
    }
    
    
}
