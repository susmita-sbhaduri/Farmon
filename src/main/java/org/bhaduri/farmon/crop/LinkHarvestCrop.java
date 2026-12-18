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
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.CropDTO;
import org.farmon.farmondto.CropProductDTO;
import org.farmon.farmondto.FarmonDTO;
import static org.farmon.farmondto.FarmonResponseCodes.DB_DUPLICATE;
import static org.farmon.farmondto.FarmonResponseCodes.DB_SEVERE;
import static org.farmon.farmondto.FarmonResponseCodes.SUCCESS;
import org.farmon.farmondto.HarvestDTO;
import org.farmon.farmondto.InventoryDTO;

/**
 *
 * @author sb
 */
@Named(value = "linkHarvestCrop")
@ViewScoped
public class LinkHarvestCrop implements Serializable {
    private String selectedCrop;
    private String selectedHarvest;
    private String cropcount;
    private String cropname;
    private HarvestDTO harvestForCrop;
    private Date linkDt = new Date();
    /**
     * Creates a new instance of LinkHarvestCrop
     */
    public LinkHarvestCrop() {
    }
    public void fillValues() {
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        CropDTO croprec = new CropDTO();
        croprec.setCropId(selectedCrop);
        farmondto.setCroprec(croprec);
        farmondto = clientService.callCropRecService(farmondto);
        cropname = farmondto.getCroprec().getCropName();
        
        harvestForCrop = new HarvestDTO();
        harvestForCrop.setHarvestid(selectedHarvest);
        farmondto.setHarvestrecord(harvestForCrop);
        farmondto = clientService.callHarvestRecService(farmondto);
        harvestForCrop = farmondto.getHarvestrecord();
    }
    
    public String linkHarvest() throws ParseException {
        String redirectUrl = "/secured/crop/editcrop?faces-redirect=true&selectedCrop=" + selectedCrop;
        
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        FacesMessage message = null;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        if (cropcount == null || cropcount.isBlank()
        || new BigDecimal(cropcount.trim()).compareTo(BigDecimal.ZERO) <= 0) {
           message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Provide the count for the selected harvest.");
            f.addMessage(null, message);
            return "/secured/crop/linkharvestcrop?faces-redirect=true&selectedCrop=" + selectedCrop
                    + "&selectedHarvest=" + selectedHarvest;
        }
        //Checking if the harvest used to exist in Inventory and then got unlinked. In that case 
        //no inventory record will be inserted in Inventory for this harvest
        InventoryDTO invrec = new InventoryDTO();
        invrec.setHarvestId(selectedHarvest);
        invrec.setCropId(selectedCrop);
        farmondto.setInventoryrec(invrec);
        farmondto = clientService.callInvForCropHarvestService(farmondto);
        List<InventoryDTO> invlist = farmondto.getInventorylist();
        int invflag = 0;
        if (invlist == null || invlist.isEmpty()) {
            CropProductDTO cropprodrec = new CropProductDTO();
            cropprodrec.setCropId(selectedCrop);
            farmondto.setCropprodrec(cropprodrec);
            farmondto = clientService.callCropprodLstCropidService(farmondto);
            List<CropProductDTO> cropproducts = farmondto.getCropprodlist();
            if (cropproducts != null) {                
                
                InventoryDTO inventoryrec;
                farmondto = clientService.callMaxInvIdService(farmondto);
                int invid = Integer.parseInt(farmondto.getInventoryrec().getInventoryId());
                if (invid == 0) {
                    invid = 1;
                } else {
                    invid = invid + 1;
                }
                int invaddres;
                for (CropProductDTO product : cropproducts) {
                    inventoryrec = new InventoryDTO();
                    inventoryrec.setInventoryId(String.valueOf(invid));                    
                    inventoryrec.setCropId(selectedCrop);
                    inventoryrec.setProductId(product.getProductId());
                    inventoryrec.setHarvestId(selectedHarvest);
                    inventoryrec.setCurrentQty("0.00");
                    inventoryrec.setLastupdatedate(sdf.format(linkDt));
                    farmondto.setInventoryrec(inventoryrec);
                    farmondto = clientService.callAddInvService(farmondto);
                    invaddres = farmondto.getResponses().getFarmon_ADD_RES();
                    if (invaddres == SUCCESS) {
                        invflag = invflag + 1;
                        invid = invid + 1;
                        inventoryrec = new InventoryDTO();
                    } else {
                        message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                                "Inventory count not be updated for the harvest to be linked");
                        f.addMessage(null, message);
                        return redirectUrl;
                    }
                }
            }
        }
        
        if (invflag >= 0) {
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
            croprec.setStartDate(sdf.format(linkDt));
            farmondto.setCroprec(croprec);
            farmondto = clientService.callAddCropService(farmondto);
            int cropaddres = farmondto.getResponses().getFarmon_ADD_RES();
            if (cropaddres == SUCCESS) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                        "Harvest linked successfully");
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

    public HarvestDTO getHarvestForCrop() {
        return harvestForCrop;
    }

    public void setHarvestForCrop(HarvestDTO harvestForCrop) {
        this.harvestForCrop = harvestForCrop;
    }
  

    public Date getLinkDt() {
        return linkDt;
    }

    public void setLinkDt(Date linkDt) {
        this.linkDt = linkDt;
    }
    
    public String getCropname() {
        return cropname;
    }

    public void setCropname(String cropname) {
        this.cropname = cropname;
    }
}
