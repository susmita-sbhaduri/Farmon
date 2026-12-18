/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSF/JSFManagedBean.java to edit this template
 */
package org.bhaduri.farmon.crop;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.CropDTO;
import org.farmon.farmondto.FarmonDTO;
import static org.farmon.farmondto.FarmonResponseCodes.DB_DUPLICATE;
import static org.farmon.farmondto.FarmonResponseCodes.DB_SEVERE;
import static org.farmon.farmondto.FarmonResponseCodes.SUCCESS;
import org.farmon.farmondto.HarvestDTO;

/**
 *
 * @author sb
 */
@Named(value = "unlinkHarvestCrop")
@ViewScoped
public class UnlinkHarvestCrop implements Serializable {

    private String selectedCrop;
    private String selectedHarvest;
    private String cropname;
    private HarvestDTO harvestForCrop;
    private CropDTO cropForCropId;
    private Date unlinkDt = new Date();
    
    public UnlinkHarvestCrop() {
        
    }
    public void fillValues() {
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        cropForCropId = new CropDTO();
        cropForCropId.setCropId(selectedCrop);
        cropForCropId.setHarvestid(selectedHarvest);
        farmondto.setCroprec(cropForCropId);
        farmondto = clientService.callCropHarRecFirstService(farmondto);
        cropForCropId = farmondto.getCroprec();
        cropname = cropForCropId.getCropName();
        
        harvestForCrop = new HarvestDTO();
        harvestForCrop.setHarvestid(selectedHarvest);
        farmondto.setHarvestrecord(harvestForCrop);
        farmondto = clientService.callHarvestRecService(farmondto);
        harvestForCrop = farmondto.getHarvestrecord();
    }
    
    public String unlinkHarvest() throws ParseException {
        String redirectUrl = "/secured/crop/editcrop?faces-redirect=true&selectedCrop=" + selectedCrop;
        
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        FacesMessage message = null;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        
        Date cropsdate = sdf.parse(cropForCropId.getStartDate());
        if (unlinkDt.before(cropsdate)) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "A Harvest cannot be unlinked and closed before the link date with the crop.");
            f.addMessage(null, message);            
            return "/secured/crop/unlinkharvestcrop?faces-redirect=true&selectedCrop=" + selectedCrop
                    + "&selectedHarvest=" + selectedHarvest;
        }
        Date harvestStartDt = sdf.parse(harvestForCrop.getSowingDate());
        if (unlinkDt.before(harvestStartDt)) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "A Harvest cannot be unlinked and closed before the link date with the crop.");
            f.addMessage(null, message);            
            return "/secured/crop/unlinkharvestcrop?faces-redirect=true&selectedCrop=" + selectedCrop
                    + "&selectedHarvest=" + selectedHarvest;
        }
        
        farmondto = clientService.callMaxIdCropService(farmondto);
        int croprecid = Integer.parseInt(farmondto.getCroprec().getId());
        if (croprecid == 0) {
            croprecid = 1;
        } else {
            croprecid = croprecid + 1;
        }
        CropDTO croprec = new CropDTO();
        croprec.setId(String.valueOf(croprecid));
        croprec.setCropId(String.valueOf(selectedCrop));
        croprec.setCropName(cropForCropId.getCropName());
        croprec.setHarvestid(selectedHarvest);
        croprec.setTotalStock(String.valueOf(0.00));
        croprec.setStartDate(sdf.format(unlinkDt));
        farmondto.setCroprec(croprec);
        farmondto = clientService.callAddCropService(farmondto);
        int cropaddres = farmondto.getResponses().getFarmon_ADD_RES();
        if (cropaddres == SUCCESS) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                    "Harvest unlinked successfully");
            f.addMessage(null, message);
        } else {
            if (cropaddres == DB_DUPLICATE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                        Integer.toString(DB_DUPLICATE));
                f.addMessage(null, message);
            }
            if (cropaddres == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                        Integer.toString(DB_SEVERE));
                f.addMessage(null, message);
            }
        }
        harvestForCrop.setHarvestDate(sdf.format(unlinkDt));
        farmondto.setHarvestrecord(harvestForCrop);
        farmondto = clientService.callEditHarvRecService(farmondto);
        int harvestCloseRes = farmondto.getResponses().getFarmon_EDIT_RES();
        if (harvestCloseRes == SUCCESS) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                    "Harvest closed successfully");
            f.addMessage(null, message);
        } else {
            if (cropaddres == DB_DUPLICATE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                        Integer.toString(DB_DUPLICATE));
                f.addMessage(null, message);
            }
            if (cropaddres == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                        Integer.toString(DB_SEVERE));
                f.addMessage(null, message);
            }
        }
        return redirectUrl;
    }

    public String getSelectedCrop() {
        return selectedCrop;
    }

    public void setSelectedCrop(String selectedCrop) {
        this.selectedCrop = selectedCrop;
    }

    public String getSelectedHarvest() {
        return selectedHarvest;
    }

    public void setSelectedHarvest(String selectedHarvest) {
        this.selectedHarvest = selectedHarvest;
    }

    public HarvestDTO getHarvestForCrop() {
        return harvestForCrop;
    }

    public void setHarvestForCrop(HarvestDTO harvestForCrop) {
        this.harvestForCrop = harvestForCrop;
    }

    public CropDTO getCropForCropId() {
        return cropForCropId;
    }

    public void setCropForCropId(CropDTO cropForCropId) {
        this.cropForCropId = cropForCropId;
    }

    public Date getUnlinkDt() {
        return unlinkDt;
    }

    public void setUnlinkDt(Date unlinkDt) {
        this.unlinkDt = unlinkDt;
    }

    public String getCropname() {
        return cropname;
    }

    public void setCropname(String cropname) {
        this.cropname = cropname;
    }
    
    
}
