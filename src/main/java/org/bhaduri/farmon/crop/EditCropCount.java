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
@Named(value = "editCropCount")
@ViewScoped
public class EditCropCount implements Serializable {

    private String selectedCrop;
    private String selectedHarvest;
    private String cropcount;
    private String cropname;
    private HarvestDTO harvestForCrop;
    private CropDTO cropForCropId;
    private Date cropDt = new Date();

    /**
     * Creates a new instance of EditCropCount
     */
    public EditCropCount() {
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
        cropname = farmondto.getCroprec().getCropName();
        
        harvestForCrop = new HarvestDTO();
        harvestForCrop.setHarvestid(selectedHarvest);
        farmondto.setHarvestrecord(harvestForCrop);
        farmondto = clientService.callHarvestRecService(farmondto);
        harvestForCrop = farmondto.getHarvestrecord();
    }

    public String saveCropCount() throws ParseException {
        String redirectUrl = "/secured/crop/editcrop?faces-redirect=true&selectedCrop=" + selectedCrop;

        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        FacesMessage message = null;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        
        Date cropsdate = sdf.parse(cropForCropId.getStartDate());
        if (cropDt.before(cropsdate)) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Crop count for a harvest cannot be updated for a date earlier than crop add date.");
            f.addMessage(null, message);            
            return "/secured/crop/editcropcount?faces-redirect=true&selectedCrop=" + selectedCrop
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
        croprec.setCropName(cropname);
        croprec.setHarvestid(selectedHarvest);
        croprec.setTotalStock(String.valueOf(cropcount));
        croprec.setStartDate(sdf.format(cropDt));
        farmondto.setCroprec(croprec);
        farmondto = clientService.callAddCropService(farmondto);
        int cropaddres = farmondto.getResponses().getFarmon_ADD_RES();
        if (cropaddres == SUCCESS) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                    "Crop count for the harvest is updated successfully");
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

    public String getCropcount() {
        return cropcount;
    }

    public void setCropcount(String cropcount) {
        this.cropcount = cropcount;
    }

    public String getCropname() {
        return cropname;
    }

    public void setCropname(String cropname) {
        this.cropname = cropname;
    }

    public HarvestDTO getHarvestForCrop() {
        return harvestForCrop;
    }

    public void setHarvestForCrop(HarvestDTO harvestForCrop) {
        this.harvestForCrop = harvestForCrop;
    }

    public Date getCropDt() {
        return cropDt;
    }

    public void setCropDt(Date cropDt) {
        this.cropDt = cropDt;
    }

    public CropDTO getCropForCropId() {
        return cropForCropId;
    }

    public void setCropForCropId(CropDTO cropForCropId) {
        this.cropForCropId = cropForCropId;
    }

}
