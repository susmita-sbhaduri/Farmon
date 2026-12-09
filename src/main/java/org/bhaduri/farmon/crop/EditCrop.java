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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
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
    
    List<HarvestDTO> unlinkedHarvestRecords;
    List<HarvestDTO> linkedHarvestRecords;
    private List<CropProductDTO> entries;
    private List<CropDTO> savedCropRecords;
    private String cropname;
    private String existingCropname;
    private Date sdate = new Date();
    private String selectedAvailableHarvestId;
    private String selectedLinkedHarvestId;
    private List<CropProductDTO> originalProductsList = new ArrayList<>();
    private Map<String, Boolean> selectedHarvestsMap = new HashMap<>();
    private Map<String, String> harvestCountsMap = new HashMap<>();
//    private Set<String> savedHarvestIds = new HashSet<>();

    public EditCrop() {
    }

    public String fillExistingDetails() throws NamingException {
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        farmondto = clientService.callActiveHarvestListService(farmondto);
        unlinkedHarvestRecords = farmondto.getHarvestlist();
        String redirectUrl = "/secured/crop/maintaincrop?faces-redirect=true";
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);

        if (unlinkedHarvestRecords == null) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure",
                    "No active harvests.");
            f.addMessage(null, message);
            return redirectUrl;
        }
        // 2. Fetch non-zero (occupied) and zero (closed) crop records
        farmondto = clientService.callNon0StockCropListService(farmondto);
        List<CropDTO> allCropnonZHar = farmondto.getCroplist();
       
        farmondto = clientService.callZeroStockCropListService(farmondto);
        List<CropDTO> allCropZHar = farmondto.getCroplist();

// 3. Collect harvest IDs from both lists
        Set<String> nonZeroHarIds = (allCropnonZHar == null)
                ? Collections.emptySet()
                : allCropnonZHar.stream()
                        .map(CropDTO::getHarvestid)
                        .filter(id -> id != null && !id.isBlank())
                        .collect(Collectors.toSet());

        Set<String> zeroHarIds = (allCropZHar == null)
                ? Collections.emptySet()
                : allCropZHar.stream()
                        .map(CropDTO::getHarvestid)
                        .filter(id -> id != null && !id.isBlank())
                        .collect(Collectors.toSet());

// 4. Remove occupied harvests, keeping any that appear in closed (zero) harvests
        unlinkedHarvestRecords.removeIf(harvest
                -> nonZeroHarIds.contains(harvest.getHarvestid())
                && !zeroHarIds.contains(harvest.getHarvestid())
        );
        
        CropDTO searchDto = new CropDTO();
        searchDto.setCropId(selectedCrop);
        farmondto.setCroprec(searchDto);
        //Crop records with totalstock > 0
        farmondto = clientService.callNon0HarListCropidService(farmondto);
        List<CropDTO> cropnonZHar = farmondto.getCroplist();
        //Crop records with totalstock = 0
        farmondto = clientService.callZeroHarListCropidService(farmondto);
        List<CropDTO> cropZHar = farmondto.getCroplist();
        //savedCropRecords should contain all the records for the crop with the harvestIds which
        //have totalstock > 0 and if there is any records with the harvestid with totalstock=0,
        //those records are removed meaning crops are closed in those harvests and those harvests 
        //are available for linking. However the cropname is shown in any case
        
        savedCropRecords = (cropnonZHar != null) ? new ArrayList<>(cropnonZHar) : new ArrayList<>();
//        cropname = savedCropRecords.get(0).getCropName();
        if (cropZHar != null && !cropZHar.isEmpty()) {
            Set<String> zeroHarvestIds = cropZHar.stream()
                    .map(CropDTO::getHarvestid)
                    .filter(id -> id != null && !id.isBlank())
                    .collect(Collectors.toSet());

            savedCropRecords.removeIf(crop -> zeroHarvestIds.contains(crop.getHarvestid()));
       
        }
        // Remove duplicate cropId + harvestid combinations (keeps the first occurrence)
        Set<String> seenKeys = new HashSet<>();
        savedCropRecords.removeIf(crop -> !seenKeys.add(crop.getCropId() + "|" + crop.getHarvestid()));



        if (savedCropRecords != null && !savedCropRecords.isEmpty()) {
            
            existingCropname = cropname;
            String hId;
            HarvestDTO harvestRecForCrop = new HarvestDTO();
            linkedHarvestRecords = new ArrayList<>();
            int i = 0;
            for (CropDTO savedRecord : savedCropRecords) {
                hId = savedRecord.getHarvestid();
                harvestRecForCrop.setHarvestid(hId);
                farmondto.setHarvestrecord(harvestRecForCrop);
                farmondto = clientService.callHarvestRecService(farmondto);
                linkedHarvestRecords.add(i, farmondto.getHarvestrecord());
                i = i + 1;    
            }
        }
        

        CropProductDTO cropprodrec = new CropProductDTO();
        cropprodrec.setCropId(selectedCrop);
        farmondto.setCropprodrec(cropprodrec);
        farmondto = clientService.callCropprodLstCropidService(farmondto);
        List<CropProductDTO> savedProducts = farmondto.getCropprodlist();
        originalProductsList = new ArrayList<>();
        if (savedProducts != null && !savedProducts.isEmpty()) {
            entries = savedProducts;
            for (CropProductDTO p : savedProducts) {
                CropProductDTO origCopy = new CropProductDTO();
                origCopy.setProductId(p.getProductId());
                origCopy.setCropId(p.getCropId());
                origCopy.setProductName(p.getProductName() == null ? "" : p.getProductName().trim());
                origCopy.setUnit(p.getUnit() == null ? "" : p.getUnit().trim());
                originalProductsList.add(origCopy);
            }
        } else {
            entries = new ArrayList<>();
        }
        entries.add(new CropProductDTO());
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

    public String unlinkHarvest() {
        String redirectUrl = "/secured/crop/editcrop?faces-redirect=true&selectedCrop=" + selectedCrop;
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        FacesMessage message = null;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        CropProductDTO cropprodrec = new CropProductDTO();
        cropprodrec.setCropId(selectedCrop);
        farmondto.setCropprodrec(cropprodrec);
        farmondto = clientService.callCropprodLstCropidService(farmondto);
        List<CropProductDTO> cropproducts = farmondto.getCropprodlist();
        if (cropproducts != null) {
            InventoryDTO inventoryrec;
            for (CropProductDTO product : cropproducts) {
                inventoryrec = new InventoryDTO();
                inventoryrec.setCropId(selectedCrop);
                inventoryrec.setProductId(product.getProductId());
                inventoryrec.setHarvestId(selectedLinkedHarvestId);

                farmondto.setInventoryrec(inventoryrec);
                farmondto = clientService.callSumForHarCropProdService(farmondto);
                String qtyString = farmondto.getInventoryrec().getCurrentQty();

                if (qtyString != null && !qtyString.trim().isEmpty()) {
                    BigDecimal qty = new BigDecimal(qtyString.trim());
                    if (qty.compareTo(BigDecimal.ZERO) > 0) {
                        message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure.",
                                "This harvest cannot be unlinked as there are inventory stocks in this harvest.");
                        f.addMessage(null, message);
                        return redirectUrl;
                    }
                }
            }
            redirectUrl = "/secured/crop/unlinkharvestcrop?faces-redirect=true&selectedCrop=" + selectedCrop
                    + "&selectedHarvest=" + selectedLinkedHarvestId;
            return redirectUrl;
        }

        return null;
    }

    public String updateProducts() {
        String redirectUrl = "/secured/crop/editcrop?faces-redirect=true&selectedCrop=" + selectedCrop;
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        int sqlFlag = 0;
        FacesMessage message = null;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        if (cropname.isBlank()) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Cropname is mandatory.",
                    "Cropname is mandatory.");
            f.addMessage("cropname", message);
            return redirectUrl;
        }

//        if (entries == null || entries.isEmpty()) {
//            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
//                    "Enter at least one product and unit.");
//            f.addMessage(null, message);
//            return redirectUrl; // Stop execution and stay on the page
//        }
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
        }
        // Filter out any rows where BOTH fields are empty
        List<CropProductDTO> validEntries = entries.stream()
                .filter(e -> (e.getProductName() != null && !e.getProductName().trim().isEmpty())
                || (e.getUnit() != null && !e.getUnit().trim().isEmpty()))
                .collect(Collectors.toList());
        // 1. Collect all database productIds from originalProductsList
        Set<String> originalProductIds = (originalProductsList == null)
                ? Collections.emptySet()
                : originalProductsList.stream()
                        .map(CropProductDTO::getProductId)
                        .filter(id -> id != null && !id.isBlank())
                        .collect(Collectors.toSet());

// 2. Collect all existing productIds remaining in validEntries (ignores new rows where productId is null)
        Set<String> validProductIds = validEntries.stream()
                .map(CropProductDTO::getProductId)
                .filter(id -> id != null && !id.isBlank())
                .collect(Collectors.toSet());

        if (!validProductIds.containsAll(originalProductIds)) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Existing product and unit cannot be deleted.");
            f.addMessage(null, message);
            return redirectUrl;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        List<CropProductDTO> newEntries = new ArrayList<>();
        List<CropProductDTO> updatedEntries = new ArrayList<>();
        for (CropProductDTO entry : validEntries) {
            String currId = entry.getProductId();
            String currName = entry.getProductName() == null ? "" : entry.getProductName().trim();
            String currUnit = entry.getUnit() == null ? "" : entry.getUnit().trim();

            entry.setProductName(currName);
            entry.setUnit(currUnit);

            // Match against originalProductsList by productId
            CropProductDTO origMatch = null;
            if (currId != null && !currId.isBlank()) {
                for (CropProductDTO orig : originalProductsList) {
                    if (currId.equals(orig.getProductId())) {
                        origMatch = orig;
                        break;
                    }
                }
            }

            if (origMatch == null) {
                // New row added in the UI (assign new productId before calling your insert service)
                entry.setCropId(selectedCrop);
                newEntries.add(entry);
            } else {
                // Existing row — check whether productName or unit changed
                boolean nameChanged = !origMatch.getProductName().equals(currName);
                boolean unitChanged = !origMatch.getUnit().equals(currUnit);

                if (nameChanged || unitChanged) {
                    // entry already carries its original productId for the UPDATE call
                    updatedEntries.add(entry);
                }
            }
        }
        int sqlflagnew = 0;
        if (!newEntries.isEmpty()) {
            int cropprodaddres;
            int cropprodflag = 0;

            for (int i = 0; i < newEntries.size(); i++) {
                CropProductDTO cropprodrec = new CropProductDTO();
                farmondto = clientService.callMaxCropprodIdService(farmondto);
                int cropprodid = Integer.parseInt(farmondto.getCropprodrec().getId());
                if (cropprodid == 0) {
                    cropprodid = 1;
                } else {
                    cropprodid = cropprodid + 1;
                }
                cropprodrec.setCropId(selectedCrop);
                farmondto.setCropprodrec(cropprodrec);
                farmondto = clientService.callMaxProdIdForCropIdService(farmondto);
                int productId = Integer.parseInt(farmondto.getCropprodrec().getProductId());
                productId = productId + 1;
                cropprodrec.setId(String.valueOf(cropprodid));
                cropprodrec.setCropId(selectedCrop);
                cropprodrec.setProductId(String.valueOf(productId));
                cropprodrec.setProductName(newEntries.get(i).getProductName());
                cropprodrec.setTotalstock("0.00");
                cropprodrec.setUnit(newEntries.get(i).getUnit());
                farmondto.setCropprodrec(cropprodrec);
                farmondto = clientService.callAddCropProdService(farmondto);
                cropprodaddres = farmondto.getResponses().getFarmon_ADD_RES();
                if (cropprodaddres == SUCCESS) {
                    newEntries.get(i).setProductId(String.valueOf(productId));
                    cropprodflag = cropprodflag + 1;
                    cropprodid = cropprodid + 1;
                    cropprodrec = new CropProductDTO();
                } else {
                    break;
                }
            }
            if (newEntries.size() == cropprodflag) {
                sqlflagnew = sqlflagnew + 1;
            } else {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "cropproduct records could not be updated correctly");
                f.addMessage(null, message);
                return redirectUrl;
            }
            if (newEntries.size() == cropprodflag) { //if cropproduct is updated sucessfully
                int invprodflag = 0;
                for (int i = 0; i < newEntries.size(); i++) {
                    int invflag = 0;
                    for (int ii = 0; ii < savedCropRecords.size(); ii++) {
                        InventoryDTO inventoryrec = new InventoryDTO();
                        farmondto = clientService.callMaxInvIdService(farmondto);
                        int invid = Integer.parseInt(farmondto.getInventoryrec().getInventoryId());
                        if (invid == 0) {
                            invid = 1;
                        } else {
                            invid = invid + 1;
                        }
                        int invaddres;
                        inventoryrec.setInventoryId(String.valueOf(invid));
                        inventoryrec.setCropId(selectedCrop);
                        inventoryrec.setProductId(newEntries.get(i).getProductId());
                        inventoryrec.setHarvestId(savedCropRecords.get(ii).getHarvestid());
                        inventoryrec.setCurrentQty("0.00");
                        inventoryrec.setLastupdatedate(savedCropRecords.get(ii).getStartDate());
                        farmondto.setInventoryrec(inventoryrec);
                        farmondto = clientService.callAddInvService(farmondto);
                        invaddres = farmondto.getResponses().getFarmon_ADD_RES();
                        if (invaddres == SUCCESS) {
                            invflag = invflag + 1;
                            invid = invid + 1;
                            inventoryrec = new InventoryDTO();
                        } else {
                            break;
                        }
                    }
                    if (savedCropRecords.size() == invflag) {
                        invprodflag = invprodflag + 1;
                    } else {
                        break;
                    }
                }
                if (newEntries.size() == invprodflag) {
                    sqlflagnew = sqlflagnew + 1;
                } else {
                    message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                            "Inventory records could not be updated correctly");
                    f.addMessage(null, message);

                    for (int i = 0; i < newEntries.size(); i++) {
                        CropProductDTO cropproddel = new CropProductDTO();
                        cropproddel.setCropId(selectedCrop);
                        cropproddel.setProductId(newEntries.get(i).getProductId());
                        farmondto.setCropprodrec(cropproddel);
                        farmondto = clientService.callDelCroprdCrpidPrdidService(farmondto);
                        int delres = farmondto.getResponses().getFarmon_DEL_RES();
                        if (delres == DB_SEVERE) {
                            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                                    "cropproduct record could not be deleted");
                            f.addMessage(null, message);
                            break;
                        }
                    }
                    return redirectUrl;
                }
                if (sqlflagnew == 2) {
                    message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                            "Product details for the crop is updated successfully.");
                    f.addMessage(null, message);
                }
            }
        }

        if (!updatedEntries.isEmpty()) {
            int cropprodaddres;
            int cropprodupdflag = 0;

            for (int i = 0; i < updatedEntries.size(); i++) {
                CropProductDTO cropprodrec = new CropProductDTO();
                cropprodrec.setCropId(selectedCrop);
                cropprodrec.setProductId(updatedEntries.get(i).getProductId());
                cropprodrec.setProductName(updatedEntries.get(i).getProductName());
                cropprodrec.setUnit(updatedEntries.get(i).getUnit());
                farmondto.setCropprodrec(cropprodrec);
                farmondto = clientService.callUpdCroprdCrpidPrdidService(farmondto);
                cropprodaddres = farmondto.getResponses().getFarmon_EDIT_RES();
                if (cropprodaddres == SUCCESS) {
                    cropprodupdflag = cropprodupdflag + 1;
                } else {
                    break;
                }
            }
            if (updatedEntries.size() == cropprodupdflag) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                        "Product details are updated successfully.");
                f.addMessage(null, message);
            } else {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "Product details could not be updated correctly.");
                f.addMessage(null, message);
                return redirectUrl;
            }
        }

        if (!cropname.equals(existingCropname)) {
            CropDTO croprec = new CropDTO();
            croprec.setCropId(selectedCrop);
            croprec.setCropName(cropname);
            farmondto.setCroprec(croprec);
            farmondto = clientService.callUpdCropForCropidService(farmondto);
            int updres = farmondto.getResponses().getFarmon_EDIT_RES();
            if (updres == SUCCESS) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                        "Cropname is updated successfully.");
                f.addMessage(null, message);
            }
            if (updres == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "crop record could not be updated");
                f.addMessage(null, message);
                return redirectUrl;
            }
        }

        return redirectUrl;
    }

   /* public String goToSaveCrop() {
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
                    } else {
                        harvestselectedcount = harvestselectedcount + 1;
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
            croprecid = Integer.parseInt(farmondto.getCroprec().getId());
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
            if (cropaddres == SUCCESS) {
                cropflag = cropflag + 1;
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
    } */

    public String getSelectedCrop() {
        return selectedCrop;
    }

    public void setSelectedCrop(String selectedCrop) {
        this.selectedCrop = selectedCrop;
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

    public List<HarvestDTO> getLinkedHarvestRecords() {
        return linkedHarvestRecords;
    }

    public void setLinkedHarvestRecords(List<HarvestDTO> linkedHarvestRecords) {
        this.linkedHarvestRecords = linkedHarvestRecords;
    }

    public List<HarvestDTO> getUnlinkedHarvestRecords() {
        return unlinkedHarvestRecords;
    }

    public void setUnlinkedHarvestRecords(List<HarvestDTO> unlinkedHarvestRecords) {
        this.unlinkedHarvestRecords = unlinkedHarvestRecords;
    }

    public String getSelectedAvailableHarvestId() {
        return selectedAvailableHarvestId;
    }

    public void setSelectedAvailableHarvestId(String selectedAvailableHarvestId) {
        this.selectedAvailableHarvestId = selectedAvailableHarvestId;
    }

    public String getSelectedLinkedHarvestId() {
        return selectedLinkedHarvestId;
    }

    public void setSelectedLinkedHarvestId(String selectedLinkedHarvestId) {
        this.selectedLinkedHarvestId = selectedLinkedHarvestId;
    }

    public List<CropDTO> getSavedCropRecords() {
        return savedCropRecords;
    }

    public void setSavedCropRecords(List<CropDTO> savedCropRecords) {
        this.savedCropRecords = savedCropRecords;
    }

    public String getExistingCropname() {
        return existingCropname;
    }

    public void setExistingCropname(String existingCropname) {
        this.existingCropname = existingCropname;
    }

    public List<CropProductDTO> getOriginalProductsList() {
        return originalProductsList;
    }

    public void setOriginalProductsList(List<CropProductDTO> originalProductsList) {
        this.originalProductsList = originalProductsList;
    }

}
