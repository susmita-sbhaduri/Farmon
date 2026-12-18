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
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.CropDTO;
import org.farmon.farmondto.CropProdWithStock;
import org.farmon.farmondto.CropProductDTO;
import org.farmon.farmondto.FarmonDTO;
import static org.farmon.farmondto.FarmonResponseCodes.DB_DUPLICATE;
import static org.farmon.farmondto.FarmonResponseCodes.DB_NON_EXISTING;
import static org.farmon.farmondto.FarmonResponseCodes.DB_SEVERE;
import static org.farmon.farmondto.FarmonResponseCodes.SUCCESS;
import org.farmon.farmondto.HarvestDTO;
import org.farmon.farmondto.InventoryDTO;
import org.primefaces.event.SelectEvent;

/**
 *
 * @author sb
 */
@Named(value = "addStock")
@ViewScoped
public class AddStock implements Serializable {

    private String selectedCrop;
    private String selectedCropName;
    private String selectedHarvest;
    private List<HarvestDTO> harvestForCrop;
    private List<CropProductDTO> cropproducts;
    private List<CropProdWithStock> displayList;
    private CropProdWithStock selectedProduct;    
    private String stock;
    private Date sdate = new Date();
    
    public AddStock() {
    }
    public void fillValues() {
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
        farmondto = clientService.callInvHarForCropService(farmondto);
        harvestForCrop = farmondto.getHarvestlist();
        //remove the harvests where the crops are closed
        croprec = new CropDTO();
        croprec.setCropId(selectedCrop);
        farmondto.setCroprec(croprec);
        farmondto = clientService.callZeroHarListCropidService(farmondto);
        List<CropDTO> cropZHar = farmondto.getCroplist();
        if (harvestForCrop != null && cropZHar != null && !cropZHar.isEmpty()) {
            Set<String> closedHarIds = cropZHar.stream()
                    .map(CropDTO::getHarvestid)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            // Remove the harvest if the crop is closed for that in Crop table that is totalstock=0
            harvestForCrop.removeIf(harvest
                    -> closedHarIds.contains(harvest.getHarvestid())                    
            );
        }
        
        CropProductDTO cropprodrec = new CropProductDTO();
        cropprodrec.setCropId(selectedCrop);
        farmondto.setCropprodrec(cropprodrec);
        farmondto = clientService.callCropprodLstCropidService(farmondto);
        cropproducts = farmondto.getCropprodlist();
        displayList = new ArrayList<>();
        if (cropproducts != null) {
            CropProdWithStock rec;
            for (CropProductDTO product : cropproducts) {
                product.setTotalstock(""); // Note: Use "" if totalstock is still a String
                String existingQty = "";
                rec = new CropProdWithStock(product,existingQty);
                displayList.add(rec);
            }
        }
    }
    
    public void onRowSelect(SelectEvent<CropProdWithStock> event) {
        CropProdWithStock newlySelected = event.getObject();

        // Loop through the entire list of products
        for (CropProdWithStock product : displayList) {
            // If the product in the loop is NOT the one they just clicked...
            if (!product.getProduct().getId().equals(newlySelected.getProduct().getId())) {
                // Clear out any amount they might have typed previously
                product.getProduct().setTotalstock(""); // Use "" if prodAmount is a String instead of Integer/Double
            }
        }
    }
    
    public void onSiteHarSelect() {
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        List<CropProdWithStock> cropprodwithstock = new ArrayList<>();
        if (cropproducts != null) {
            CropProdWithStock rec;
            for (CropProductDTO product : cropproducts) {
                
                InventoryDTO inventoryrec = new InventoryDTO();
                inventoryrec.setCropId(selectedCrop);
                inventoryrec.setProductId(product.getProductId());
                inventoryrec.setHarvestId(this.selectedHarvest);
                farmondto.setInventoryrec(inventoryrec);
                farmondto = clientService.callSumForHarCropProdService(farmondto);
                String qtyString = farmondto.getInventoryrec().getCurrentQty();
                boolean hasStock = false;
                if (qtyString != null && !qtyString.trim().isEmpty()) {
                    BigDecimal qty = new BigDecimal(qtyString.trim());
                    if (qty.compareTo(BigDecimal.ZERO) > 0) {
                        hasStock = true;
                    }
                }
                product.setTotalstock("");// so that Amound field does not show previously saved value
                if (hasStock) {
                    rec = new CropProdWithStock(product,qtyString);                    
                    cropprodwithstock.add(rec);
                } else {
                    rec = new CropProdWithStock(product,"0");                    
                    cropprodwithstock.add(rec);
                }
            }
        }
        displayList=cropprodwithstock;
        // 7. Safety cleanup: Reset the selected row just in case the row they 
    // had previously clicked on was just hidden!
        this.selectedProduct = null;
    }
    public String goToAddStock() throws ParseException {
        
        String redirectUrl = "/secured/crop/maintaincrop?faces-redirect=true";
        int sqlFlag = 0;
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
             
        if (selectedHarvest == null||selectedHarvest.trim().isEmpty()) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Select one site and harvest.");
            f.addMessage(null, message);
            return redirectUrl;
        }
        
        if (selectedProduct == null) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Select one Product.");
            f.addMessage(null, message);
            return redirectUrl;
        }
        
        if (selectedProduct.getProduct().getTotalstock() == null|| selectedProduct.getProduct().getTotalstock().trim().isEmpty()) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Provide a valid Amount.");
            f.addMessage(null, message);
            return redirectUrl;
        }
        FarmonDTO farmondto= new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        CropDTO croprec = new CropDTO();
        croprec.setCropId(selectedCrop);
        croprec.setHarvestid(selectedHarvest);
        farmondto.setCroprec(croprec);
        farmondto = clientService.callCropHarRecFirstService(farmondto);
        croprec = farmondto.getCroprec();
        String cropadddate = croprec.getStartDate();
        Date cropsdate = sdf.parse(cropadddate);
        if (sdate.before(cropsdate)) {
            message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                    "Stock taking date cannot be before the corresponding crop add date for the selected harvest.");
            f.addMessage(null, message);
            return redirectUrl;
        }
        
        InventoryDTO inventoryrec = new InventoryDTO();
        farmondto = clientService.callMaxInvIdService(farmondto);
        int invid = Integer.parseInt(farmondto.getInventoryrec().getInventoryId());
        if (invid == 0) {
            invid = 1;
        } else {
            invid = invid + 1;
        }
        inventoryrec.setInventoryId(String.valueOf(invid));
        inventoryrec.setCropId(selectedCrop);
        inventoryrec.setProductId(selectedProduct.getProduct().getProductId());
        inventoryrec.setHarvestId(selectedHarvest);
        inventoryrec.setCurrentQty(selectedProduct.getProduct().getTotalstock());
        inventoryrec.setLastupdatedate(sdf.format(sdate));
        
        farmondto.setInventoryrec(inventoryrec);
        farmondto = clientService.callAddInvService(farmondto);
        int invaddres = farmondto.getResponses().getFarmon_ADD_RES();
        if (invaddres == SUCCESS) {
            sqlFlag = sqlFlag + 1;
        } else {
            if (invaddres == DB_DUPLICATE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                        "The product is already added, product name =" + selectedProduct.getProduct().getProductName());
                f.addMessage(null, message);
            }
            if (invaddres == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                        "Failure on adding stock");
                f.addMessage(null, message);
            }
            return redirectUrl;
        }
        CropProductDTO cropprodrec = new CropProductDTO();
        cropprodrec.setCropId(selectedCrop);
        cropprodrec.setProductId(selectedProduct.getProduct().getProductId());
        
        farmondto.setCropprodrec(cropprodrec);
        farmondto = clientService.callCropprodForCropProdService(farmondto);
        cropprodrec = farmondto.getCropprodrec();
        
        float appliedQuantity = Float.parseFloat(cropprodrec.getTotalstock());
        appliedQuantity = appliedQuantity+Float.parseFloat(selectedProduct.getProduct().getTotalstock());
        cropprodrec.setTotalstock(String.format("%.2f", appliedQuantity));
        farmondto.setCropprodrec(cropprodrec);        
        farmondto = clientService.callEditCropProdService(farmondto);
        
        int response = farmondto.getResponses().getFarmon_EDIT_RES();
        if (response == SUCCESS) {
            sqlFlag = sqlFlag + 1;            
           
        } else {
            if (response == DB_NON_EXISTING) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                         "Cropproduct does not exist.");
                f.addMessage(null, message);
            }
            if (response == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Failure.",
                         "Failure on editing cropproduct");
                f.addMessage(null, message);
            }
            farmondto.setInventoryrec(inventoryrec); 
            farmondto = clientService.callDelInventoryRecService(farmondto);
            int delinv = farmondto.getResponses().getFarmon_DEL_RES();
            if (delinv == DB_SEVERE) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "Inventory record could not be deleted");
                f.addMessage(null, message);
            }
            return redirectUrl;
        }
        if (sqlFlag == 2) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                    "Stock added to inventory successfully.");
            f.addMessage(null, message);
        }
        return redirectUrl;
        
    }
    
    public List<CropProdWithStock> getDisplayList() {
        return displayList;
    }

    public void setDisplayList(List<CropProdWithStock> displayList) {    
        this.displayList = displayList;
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

    

    public List<HarvestDTO> getHarvestForCrop() {
        return harvestForCrop;
    }

    public void setHarvestForCrop(List<HarvestDTO> harvestForCrop) {
        this.harvestForCrop = harvestForCrop;
    }

    public List<CropProductDTO> getCropproducts() {
        return cropproducts;
    }

    public void setCropproducts(List<CropProductDTO> cropproducts) {
        this.cropproducts = cropproducts;
    }

    public CropProdWithStock getSelectedProduct() {
        return selectedProduct;
    }

    public void setSelectedProduct(CropProdWithStock selectedProduct) {
        this.selectedProduct = selectedProduct;
    }
    
    public String getStock() {
        return stock;
    }

    public void setStock(String stock) {
        this.stock = stock;
    }    

    public Date getSdate() {
        return sdate;
    }

    public void setSdate(Date sdate) {
        this.sdate = sdate;
    }
    
}
