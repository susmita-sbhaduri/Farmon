/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSF/JSFManagedBean.java to edit this template
 */
package org.bhaduri.farmon.crop;

import jakarta.inject.Named;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.CropDTO;
import org.farmon.farmondto.CropProductDTO;
import org.farmon.farmondto.FarmonDTO;
import static org.farmon.farmondto.FarmonResponseCodes.SUCCESS;
import org.farmon.farmondto.HarvestDTO;
import org.farmon.farmondto.InvDetails;
import org.farmon.farmondto.InventoryDTO;

/**
 *
 * @author sb
 */
@Named(value = "editStock")
@ViewScoped
public class EditStock implements Serializable {

    private String selectedCrop;
    private String selectedCropName;
    private String selectedHarvest;
    private HarvestDTO harvestForCrop;
    private List<CropProductDTO> cropproducts;
    private List<InvDetails> inventories;
    private List<String> existingAmounts;
    
    public EditStock() {
    }
    public String fillValues() {
        String redirectUrl = "/secured/crop/maintaincrop";
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        CropDTO croprec = new CropDTO();
        croprec.setCropId(selectedCrop);
        farmondto.setCroprec(croprec);
        farmondto = clientService.callCropRecService(farmondto);
        croprec = farmondto.getCroprec();
        selectedCropName = croprec.getCropName();

        InventoryDTO invrec = new InventoryDTO();
        invrec.setCropId(selectedCrop);
        farmondto.setInventoryrec(invrec);
        farmondto = clientService.callLastInvHarForCropService(farmondto);
        harvestForCrop = farmondto.getHarvestrecord();
        //** Redundant check may be
        //check if the harvest has the crops closed
        croprec = new CropDTO();
        croprec.setCropId(selectedCrop);
        farmondto.setCroprec(croprec);
        farmondto = clientService.callZeroHarListCropidService(farmondto);
        List<CropDTO> cropZHar = farmondto.getCroplist();
        Set<String> closedHarIds = (cropZHar == null)
        ? Collections.emptySet()
                : cropZHar.stream()
                        .map(CropDTO::getHarvestid)
                        .collect(Collectors.toSet());
        // Check if the single harvestForCrop DTO is closed (totalstock = 0)
        if (harvestForCrop != null && closedHarIds.contains(harvestForCrop.getHarvestid())) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "The crop is closed in the last updated harvest.");
            f.addMessage(null, message);
            return redirectUrl;
        }

        CropProductDTO cropprodrec = new CropProductDTO();
        cropprodrec.setCropId(selectedCrop);
        farmondto.setCropprodrec(cropprodrec);
        farmondto = clientService.callCropprodLstCropidService(farmondto);
        cropproducts = farmondto.getCropprodlist();
        if (cropproducts != null) {
            InvDetails invdetailsrec;
            InventoryDTO inventoryrec;
            inventories = new ArrayList<>();
            existingAmounts = new ArrayList<>();
            for (CropProductDTO product : cropproducts) {
                inventoryrec = new InventoryDTO();
                inventoryrec.setCropId(selectedCrop);
                inventoryrec.setProductId(product.getProductId());
                inventoryrec.setHarvestId(harvestForCrop.getHarvestid());
                farmondto.setInventoryrec(inventoryrec);
                farmondto = clientService.callSaleHarCropProdService(farmondto);
                List<InventoryDTO> saleinv = farmondto.getInventorylist();
                if (saleinv == null || saleinv.isEmpty()) {// atleast one sale is done for the cropprod and harvest, 
                                                           // Hence product Stock record cannot be updated
                    invdetailsrec = new InvDetails();
                    invdetailsrec.setCropId(selectedCrop);
                    invdetailsrec.setHarvestId(harvestForCrop.getHarvestid());
                    invdetailsrec.setProductId(product.getProductId());
                    farmondto.setInvdetailsrec(invdetailsrec);
                    farmondto = clientService.callLatestInvForCropService(farmondto);
                    invdetailsrec = farmondto.getInvdetailsrec();
                    if (invdetailsrec != null) {
                        inventories.add(invdetailsrec);
                        existingAmounts.add(invdetailsrec.getCurrentQty());
                    }
                }
                
            }
        }
        return null;
    }
    
    public String goToEditStock() throws ParseException {
        
        String redirectUrl = "/secured/crop/editstock?faces-redirect=true&selectedCrop="+ selectedCrop;
        int sqlFlag = 0;
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        FarmonDTO farmondto= new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        CropDTO croprec = new CropDTO();
        croprec.setCropId(selectedCrop);
        croprec.setHarvestid(harvestForCrop.getHarvestid());
        farmondto.setCroprec(croprec);
        farmondto = clientService.callCropHarRecFirstService(farmondto);
        croprec = farmondto.getCroprec();
        String cropadddate = croprec.getStartDate();
        Date cropsdate = sdf.parse(cropadddate);
        
        InventoryDTO inventoryrec; 
        CropProductDTO cropprodrec;        
        int inveditres;
        int invrec = 0;
        String oldAmount;
        for (int i = 0; i < inventories.size(); i++) {
            InvDetails inventory = inventories.get(i);
            oldAmount = existingAmounts.get(i);
            inventoryrec = new InventoryDTO();
            cropprodrec = new CropProductDTO();
            inventoryrec.setInventoryId(inventory.getInventoryId());
            inventoryrec.setCropId(inventory.getCropId());
            inventoryrec.setProductId(inventory.getProductId());
            inventoryrec.setHarvestId(inventory.getHarvestId());
            inventoryrec.setCurrentQty(inventory.getCurrentQty());
            if (inventory.getCurrentQty() == null || inventory.getCurrentQty().trim().isEmpty()) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "Please provide a non-zero amount.");
                f.addMessage(null, message);
                return redirectUrl;
            }
            
            if (sdf.parse(inventory.getLastupdatedate()).before(cropsdate)) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "Stock taking date cannot be before the corresponding crop add date for the harvest.");
                f.addMessage(null, message);
                return redirectUrl;
            }
            inventoryrec.setLastupdatedate(inventory.getLastupdatedate());
            farmondto.setInventoryrec(inventoryrec);
            farmondto = clientService.callEditInvService(farmondto);
            inveditres = farmondto.getResponses().getFarmon_EDIT_RES();
            if (inveditres == SUCCESS) {                
                cropprodrec.setCropId(inventory.getCropId());
                cropprodrec.setProductId(inventory.getProductId());
                farmondto.setCropprodrec(cropprodrec);
                farmondto = clientService.callCropprodForCropProdService(farmondto);
                cropprodrec = farmondto.getCropprodrec();

                float quantity = Float.parseFloat(cropprodrec.getTotalstock());                
                quantity = quantity - Float.parseFloat(oldAmount)+Float.parseFloat(inventory.getCurrentQty());
                cropprodrec.setTotalstock(String.format("%.2f", quantity));
                farmondto.setCropprodrec(cropprodrec);
                farmondto = clientService.callEditCropProdService(farmondto);
                int response = farmondto.getResponses().getFarmon_EDIT_RES();
                if (response == SUCCESS) {
                    invrec = invrec + 1;
                } else {
                    break;
                }
            }
        }
        
        if(invrec == inventories.size()){
            sqlFlag = sqlFlag+1;
        } 
        if (sqlFlag == 1) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                    "Last Stock updated in inventory successfully.");
            f.addMessage(null, message);
//            this.fillValues();
//            return "/secured/crop/editstock?faces-redirect=true&selectedCrop="+ selectedCrop;
        } 
//        else return null;
        
        return redirectUrl;
    }
    
    public String getSelectedCrop() {
        return selectedCrop;
    }

    public void setSelectedCrop(String selectedCrop) {
        this.selectedCrop = selectedCrop;
    }

    public String getSelectedCropName() {
        return selectedCropName;
    }

    public void setSelectedCropName(String selectedCropName) {
        this.selectedCropName = selectedCropName;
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

    public List<CropProductDTO> getCropproducts() {
        return cropproducts;
    }

    public void setCropproducts(List<CropProductDTO> cropproducts) {
        this.cropproducts = cropproducts;
    }

    public List<InvDetails> getInventories() {
        return inventories;
    }

    public void setInventories(List<InvDetails> inventories) {
        this.inventories = inventories;
    }

    public List<String> getExistingAmounts() {
        return existingAmounts;
    }

    public void setExistingAmounts(List<String> existingAmounts) {
        this.existingAmounts = existingAmounts;
    }
    
    
}
