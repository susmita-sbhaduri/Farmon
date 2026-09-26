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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.naming.NamingException;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.CropDTO;
import org.farmon.farmondto.CropProductDTO;
import org.farmon.farmondto.FarmonDTO;
import static org.farmon.farmondto.FarmonResponseCodes.DB_SEVERE;
import static org.farmon.farmondto.FarmonResponseCodes.SUCCESS;
import org.farmon.farmondto.HarvestDTO;
import org.farmon.farmondto.InventoryDTO;

/**
 *
 * @author sb
 */
@Named(value = "editCrop")
@ViewScoped
public class EditCrop implements Serializable {
    
    private String selectedCrop;
    List<HarvestDTO> activeHarvests;
    private List<CropProductDTO> entries;
    private String cropname;    
    private Date sdate = new Date();
    private Map<String, Boolean> selectedHarvestsMap = new HashMap<>();
    private Map<String, String> harvestCountsMap = new HashMap<>();
    private Set<String> savedHarvestIds = new HashSet<>();
    
    public EditCrop() {
    }
    public String fillExistingDetails() throws NamingException {
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        farmondto = clientService.callActiveHarvestListService(farmondto);
        activeHarvests = farmondto.getHarvestlist();

        farmondto = clientService.callDistinctHarInvService(farmondto);
        List<HarvestDTO> existingharvests = farmondto.getHarvestlist();
        
        
        CropDTO searchDto = new CropDTO();
        searchDto.setCropId(selectedCrop);
        farmondto.setCroprec(searchDto);
        
        farmondto = clientService.callCropListForCropidService(farmondto); 
        List<CropDTO> savedCropRecords = farmondto.getCroplist();
        
        Set<String> currentCropHarvestIds = new HashSet<>();
        
        if (savedCropRecords != null && !savedCropRecords.isEmpty()) {
            cropname = savedCropRecords.get(0).getCropName();
            String hId;
            for (CropDTO savedRecord : savedCropRecords) {
                hId = savedRecord.getHarvestid();

                currentCropHarvestIds.add(hId); // Save ID for the filter step below                
                savedHarvestIds.add(hId);//Track the ID so the XHTML knows to lock it
                // Check the box
                selectedHarvestsMap.put(hId, true);

                // Fill the count (Assuming TotalStock holds the count string)
                harvestCountsMap.put(hId, savedRecord.getTotalStock());
            }
        }
        if (activeHarvests != null && existingharvests != null) {
            Set<String> existingIds = existingharvests.stream()
                    .map(HarvestDTO::getHarvestid)
                    .collect(Collectors.toSet());

            // Remove the harvest ONLY IF it is in use by someone else 
            // (!currentCropHarvestIds.contains prevents removing the ones we are editing)
            activeHarvests.removeIf(harvest
                    -> existingIds.contains(harvest.getHarvestid())
                    && !currentCropHarvestIds.contains(harvest.getHarvestid())
            );
        }
        
        CropProductDTO cropprodrec = new CropProductDTO();
        cropprodrec.setCropId(selectedCrop);
        farmondto.setCropprodrec(cropprodrec);
        farmondto = clientService.callCropprodLstCropidService(farmondto);
        List<CropProductDTO> savedProducts = farmondto.getCropprodlist();
        if (savedProducts != null && !savedProducts.isEmpty()) {
            entries = savedProducts;
        } else {
            entries = new ArrayList<>();
        }
        entries.add(new CropProductDTO());

        String redirectUrl = "/secured/crop/maintaincrop?faces-redirect=true";
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);

        if (activeHarvests == null) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                    "No active harvests.");
            f.addMessage(null, message);
            return redirectUrl;
        } 
        return null;       
    }
    
    // Ajax listener fired when an input value changes
    public void onInputChanged(int rowIndex) {

        if (rowIndex == entries.size() - 1) {
            CropProductDTO lastEntry = entries.get(rowIndex);

            // If the user typed something in either box, add a new blank row
            boolean isProdFilled = lastEntry.getProductName() != null && !lastEntry.getProductName().trim().isEmpty();
            boolean isUnitFilled = lastEntry.getUnit() != null && !lastEntry.getUnit().trim().isEmpty();

            if (isProdFilled || isUnitFilled) {
                entries.add(new CropProductDTO());
            }
        }
    }
    
    public String goToSaveCrop() {
        String redirectUrl = "/secured/crop/maintaincrop?faces-redirect=true";
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        int sqlFlag = 0;
        FacesMessage message = null;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        
        Map<HarvestDTO, Integer> selectedHarvestsWithCounts = new LinkedHashMap<>();
        int harvestselectedcount = 0;
        boolean hasSelection = false;
        boolean hasInvalidCount = false;
        if (selectedHarvestsMap != null) {
            for (HarvestDTO harvest : activeHarvests) {
                String id = harvest.getHarvestid();

                Boolean isSelected = selectedHarvestsMap.get(id);

                if (Boolean.TRUE.equals(isSelected)) {
                    hasSelection = true;

                    String countStr = harvestCountsMap.get(id);
                    int count = 0;

                    if (countStr != null && !countStr.trim().isEmpty()) {
                        count = Integer.parseInt(countStr.trim());
                    }
                    if (count <= 0) {
                        hasInvalidCount = true;
                        break;
                    }
                    else{
                        harvestselectedcount = harvestselectedcount+1;
                        selectedHarvestsWithCounts.put(harvest, count);
                    }

                }
            }
        }
        if (!hasSelection) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Select at least one harvest.",
                    "Select at least one harvest.");
            f.addMessage("harvest", message);
            return redirectUrl;
        }

        if (hasInvalidCount) {
           message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Provide the count for the selected harvest.",
                    "Provide the count for the selected harvest.");
            f.addMessage("harvest", message);
            return redirectUrl;
        }

        if (cropname.isBlank()) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Cropname is mandatory.",
                    "Cropname is mandatory.");
            f.addMessage("cropname", message);
            return redirectUrl;
        }

        if (entries == null || entries.isEmpty()) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Enter at least one product and unit.");
            f.addMessage(null, message);
            return redirectUrl; // Stop execution and stay on the page
        }
        boolean isTableDataFilled = true;
        for (int i = 0; i < entries.size(); i++) {
            CropProductDTO entry = entries.get(i);
            boolean isProdFilled = entry.getProductName() != null && !entry.getProductName().trim().isEmpty();
            boolean isUnitFilled = entry.getUnit() != null && !entry.getUnit().trim().isEmpty();

            // If it's a half-filled row, block the save and show a message
            if ((isProdFilled && !isUnitFilled) || (!isProdFilled && isUnitFilled)) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure.",
                        "Both products and corresponding units are mandatory.");
                f.addMessage(null, message);
                return redirectUrl;
            }

            if (!isProdFilled && !isUnitFilled && i == 0) {
                isTableDataFilled = false;
            }
        }
        if (!isTableDataFilled) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Enter at least one product and unit.");
            f.addMessage(null, message);
            return redirectUrl;
        }
        // Filter out any rows where BOTH fields are empty
        List<CropProductDTO> validEntries = entries.stream()
                .filter(e -> (e.getProductName() != null && !e.getProductName().trim().isEmpty())
                || (e.getUnit() != null && !e.getUnit().trim().isEmpty()))
                .collect(Collectors.toList());
        
        int cropflag = 0;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        CropDTO croprec = new CropDTO();
        farmondto = clientService.callMaxCropIdService(farmondto);
        int cropid = Integer.parseInt(farmondto.getCroprec().getCropId());
        if (cropid == 0) {
            cropid = 1;
        } else {
            cropid = cropid + 1;
        }
        int croprecid;
        for (Map.Entry<HarvestDTO, Integer> entry : selectedHarvestsWithCounts.entrySet()) {
//        for (HarvestDTO harvest : selectedHarvests) {
            HarvestDTO selectedHarvest = entry.getKey();
            Integer finalCount = entry.getValue();
            farmondto = clientService.callMaxIdCropService(farmondto);
            croprecid= Integer.parseInt(farmondto.getCroprec().getId());
            if (croprecid == 0) {
                croprecid = 1;
            } else {
                croprecid = croprecid + 1;
            }
            croprec.setId(String.valueOf(croprecid));
            croprec.setCropId(String.valueOf(cropid));
            croprec.setCropName(cropname);
            croprec.setHarvestid(selectedHarvest.getHarvestid());
            croprec.setHarvestName(selectedHarvest.getHarvestName());
            croprec.setTotalStock(String.valueOf(finalCount));

            
            croprec.setStartDate(sdf.format(sdate));
            farmondto.setCroprec(croprec);
            farmondto = clientService.callAddCropService(farmondto);
            int cropaddres = farmondto.getResponses().getFarmon_ADD_RES();
            if (cropaddres == SUCCESS){
                cropflag = cropflag+1;
                croprec = new CropDTO();
            } else {
                break;
            }
        }
        if (cropflag == harvestselectedcount) {
            sqlFlag = sqlFlag + 1;
        } else {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                    "Failure on adding crop");
            f.addMessage(null, message);  
            
            if (cropflag > 0) {
                croprec.setCropId(String.valueOf(cropid));
                farmondto.setCroprec(croprec);
                farmondto = clientService.callDelCropCropidService(farmondto);
                int delres = farmondto.getResponses().getFarmon_DEL_RES();
                if (delres == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                            "crop record could not be deleted");
                    f.addMessage(null, message);
                }
            }
            return redirectUrl;
        }

        int cropprodflag = 0;
        int productId = 0;
        CropProductDTO cropprodrec = new CropProductDTO();
        farmondto = clientService.callMaxCropprodIdService(farmondto);
        int cropprodid = Integer.parseInt(farmondto.getCropprodrec().getId());
        if (cropprodid == 0) {
            cropprodid = 1;
        } else {
            cropprodid = cropprodid + 1;
        }
        int cropprodaddres;
        for (int i = 0; i < validEntries.size(); i++) {
            CropProductDTO entry = validEntries.get(i);
            cropprodrec.setId(String.valueOf(cropprodid));
            cropprodrec.setCropId(String.valueOf(cropid));
            productId = productId + 1;
            cropprodrec.setProductId(String.valueOf(productId));
            cropprodrec.setProductName(entry.getProductName());
            cropprodrec.setTotalstock("0.00");
            cropprodrec.setUnit(entry.getUnit());
            farmondto.setCropprodrec(cropprodrec);
            farmondto = clientService.callAddCropProdService(farmondto);
            cropprodaddres = farmondto.getResponses().getFarmon_ADD_RES();
            if (cropprodaddres == SUCCESS) {
                cropprodflag = cropprodflag + 1;
                cropprodid = cropprodid + 1;
                cropprodrec = new CropProductDTO();
            } else {
                break;
            }
        }

        if (validEntries.size() == cropprodflag) {
            sqlFlag = sqlFlag + 1;
        } else {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                    "Failure on adding product");
            f.addMessage(null, message);
            
            croprec.setCropId(String.valueOf(cropid));
            farmondto.setCroprec(croprec);
            farmondto = clientService.callDelCropCropidService(farmondto);
            int delres = farmondto.getResponses().getFarmon_DEL_RES();
            if (delres == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "crop record could not be deleted");
                f.addMessage(null, message);
            }
            if (cropprodflag > 0) {
                cropprodrec.setCropId(String.valueOf(cropid));
                farmondto.setCropprodrec(cropprodrec);
                farmondto = clientService.callDelCropprodCropidService(farmondto);
                int delrescropprod = farmondto.getResponses().getFarmon_DEL_RES();
                if (delrescropprod == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                            "cropproduct record could not be deleted");
                    f.addMessage(null, message);
                }
            }
            return redirectUrl;
        }

        int invflag = 0;
        InventoryDTO inventoryrec = new InventoryDTO();
        farmondto = clientService.callMaxInvIdService(farmondto);
        int invid = Integer.parseInt(farmondto.getInventoryrec().getInventoryId());
        if (invid == 0) {
            invid = 1;
        } else {
            invid = invid + 1;
        }
        int invaddres;
        int cropprodcount;
        HarvestDTO selectedHarvest;
        for (Map.Entry<HarvestDTO, Integer> entry : selectedHarvestsWithCounts.entrySet()) {
//        for (HarvestDTO harvest : selectedHarvests){
//        for (Integer id : selectedHarvestIds) {
            selectedHarvest = entry.getKey();
            cropprodcount = 0;
            productId = 0;
            for (int i = 0; i < validEntries.size(); i++) {
                inventoryrec.setInventoryId(String.valueOf(invid));
                inventoryrec.setCropId(String.valueOf(cropid));
                productId = productId + 1;
                inventoryrec.setProductId(String.valueOf(productId));
                inventoryrec.setHarvestId(String.valueOf(selectedHarvest.getHarvestid()));
                inventoryrec.setCurrentQty("0.00");
                inventoryrec.setLastupdatedate(sdf.format(sdate));
                farmondto.setInventoryrec(inventoryrec);
                farmondto = clientService.callAddInvService(farmondto);
                invaddres = farmondto.getResponses().getFarmon_ADD_RES();
                if (invaddres == SUCCESS) {
                    invflag = invflag + 1;
                    invid = invid + 1;
                    inventoryrec = new InventoryDTO();
                    cropprodcount = cropprodcount + 1;
                } else {
                    break;
                }
            }
            if (cropprodcount < validEntries.size()) {
                break;
            }
        }
        if ((selectedHarvestsWithCounts.size() * validEntries.size()) == invflag) {
            sqlFlag = sqlFlag + 1;
        } else {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                    "Failure on adding product in the inventory");
            f.addMessage(null, message);
            croprec.setCropId(String.valueOf(cropid));
            farmondto.setCroprec(croprec);
            farmondto = clientService.callDelCropCropidService(farmondto);
            int delres = farmondto.getResponses().getFarmon_DEL_RES();
            if (delres == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "crop record could not be deleted");
                f.addMessage(null, message);
            }
            cropprodrec.setCropId(String.valueOf(cropid));
            farmondto.setCropprodrec(cropprodrec);
            farmondto = clientService.callDelCropprodCropidService(farmondto);
            int delrescropprod = farmondto.getResponses().getFarmon_DEL_RES();
            if (delrescropprod == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "cropproduct record could not be deleted");
                f.addMessage(null, message);
            }
            if (invflag > 0) {
                inventoryrec.setCropId(String.valueOf(cropid));
                farmondto.setInventoryrec(inventoryrec);
                farmondto = clientService.callDelInventoryForCropidService(farmondto);
                int delresinv = farmondto.getResponses().getFarmon_DEL_RES();
                if (delresinv == DB_SEVERE) {
                    message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                            "inventory record could not be deleted");
                    f.addMessage(null, message);
                }
            }
            return redirectUrl;
        }
        if (sqlFlag == 3) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                    "Crop added to inventory successfully.");
            f.addMessage(null, message);
        }
        return redirectUrl;
    }

    public String getSelectedCrop() {
        return selectedCrop;
    }

    public void setSelectedCrop(String selectedCrop) {
        this.selectedCrop = selectedCrop;
    }

    public List<HarvestDTO> getActiveHarvests() {
        return activeHarvests;
    }

    public void setActiveHarvests(List<HarvestDTO> activeHarvests) {
        this.activeHarvests = activeHarvests;
    }

    public List<CropProductDTO> getEntries() {
        return entries;
    }

    public void setEntries(List<CropProductDTO> entries) {
        this.entries = entries;
    }

    public String getCropname() {
        return cropname;
    }

    public void setCropname(String cropname) {
        this.cropname = cropname;
    }

    public Date getSdate() {
        return sdate;
    }

    public void setSdate(Date sdate) {
        this.sdate = sdate;
    }

    public Map<String, Boolean> getSelectedHarvestsMap() {
        return selectedHarvestsMap;
    }

    public void setSelectedHarvestsMap(Map<String, Boolean> selectedHarvestsMap) {
        this.selectedHarvestsMap = selectedHarvestsMap;
    }

    public Map<String, String> getHarvestCountsMap() {
        return harvestCountsMap;
    }

    public void setHarvestCountsMap(Map<String, String> harvestCountsMap) {
        this.harvestCountsMap = harvestCountsMap;
    }
    
    public Set<String> getSavedHarvestIds() {
        return savedHarvestIds;
    }

    public void setSavedHarvestIds(Set<String> savedHarvestIds) {
        this.savedHarvestIds = savedHarvestIds;
    }

}
