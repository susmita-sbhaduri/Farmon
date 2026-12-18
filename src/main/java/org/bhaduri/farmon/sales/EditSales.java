/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSF/JSFManagedBean.java to edit this template
 */
package org.bhaduri.farmon.sales;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.BuyerDTO;
import org.farmon.farmondto.CropDTO;
import org.farmon.farmondto.CropProductDTO;
import org.farmon.farmondto.ExpenseDTO;
import org.farmon.farmondto.FarmonDTO;
import static org.farmon.farmondto.FarmonResponseCodes.SUCCESS;
import org.farmon.farmondto.HarvestDTO;
import org.farmon.farmondto.InvDetails;
import org.farmon.farmondto.InventoryDTO;
import org.farmon.farmondto.SalesDTO;

/**
 *
 * @author sb
 */
@Named(value = "editSales")
@ViewScoped
public class EditSales implements Serializable {

    private String selectedCrop;
    private String selectedCropName;
    private String selectedHarvest;
    private HarvestDTO harvestForCrop;
    private List<CropProductDTO> cropproducts;
    private List<SalesDTO> salesrecords;
    private List<BuyerDTO> buyerlist;
    private List<String> existingAmounts;
    private List<String> existPriceperUnit;
    private List<String> existUpdDate;
    
    public EditSales() {
    }
    public String fillValues() {
        String redirectUrl = "/secured/crop/maintainsales";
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

        SalesDTO salesrecord = new SalesDTO();
        salesrecord.setCropId(selectedCrop);
        farmondto.setSalesrec(salesrecord);
        farmondto = clientService.callLastSalesHarForCropService(farmondto);
        harvestForCrop = farmondto.getHarvestrecord();
        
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
        salesrecords = new ArrayList<>();
        if (cropproducts != null) {
            SalesDTO salesrec;
            existingAmounts = new ArrayList<>();
            existPriceperUnit = new ArrayList<>();
            existUpdDate = new ArrayList<>();
            for (CropProductDTO product : cropproducts) {
                InventoryDTO inventoryrec = new InventoryDTO();
                inventoryrec.setCropId(selectedCrop);
                inventoryrec.setProductId(product.getProductId());
                inventoryrec.setHarvestId(harvestForCrop.getHarvestid());
                farmondto.setInventoryrec(inventoryrec);
                farmondto = clientService.callSumForHarCropProdService(farmondto);
                String qtyString = farmondto.getInventoryrec().getCurrentQty();
                                
                salesrec = new SalesDTO();
                salesrec.setCropId(selectedCrop);
                salesrec.setProdId(product.getProductId());
                salesrec.setHarvestId(harvestForCrop.getHarvestid());
                farmondto.setSalesrec(salesrec);
                farmondto = clientService.callLatestSalesForCropService(farmondto);    
                
                salesrec = farmondto.getSalesrec();
                if (salesrec != null) {
                    salesrec.setCurrentInventoryQty(qtyString);
                    salesrecords.add(salesrec);
                    existingAmounts.add(salesrec.getQuantitySold());
//                    existPriceperUnit.add(salesrec.getPriceperUnit());
//                    existUpdDate.add(salesrec.getSalesDate());
                }
            }
        }
        farmondto = clientService.callBuyerListService(farmondto);
        buyerlist = farmondto.getBuyerlist();
        return null;
    }
    
    public String goToEditSales() throws ParseException {
        String redirectUrl = "/secured/sales/editsales?faces-redirect=true&selectedCrop="+ selectedCrop;       
        FacesMessage message;
        FacesContext f = FacesContext.getCurrentInstance();
        f.getExternalContext().getFlash().setKeepMessages(true);
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();

        InventoryDTO invrec;
        CropProductDTO cropprodrec;
        ExpenseDTO exprec;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        int inveditres;
        int saleseditres;
        int cropprodres;
        int expeditres;
        int reccount = 0;
        String oldAmount;
//        String oldPricePerUnit;
//        String oldUpdDate;
        for (int i = 0; i < salesrecords.size(); i++) {
            SalesDTO salesrec = salesrecords.get(i);
            oldAmount = existingAmounts.get(i);
//            oldPricePerUnit = existPriceperUnit.get(i);
//            oldUpdDate = existUpdDate.get(i);
            if (salesrec.getQuantitySold() == null || salesrec.getQuantitySold().trim().isEmpty()) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "Quantity sold cannot be zero.");
                f.addMessage(null, message);
                return redirectUrl;
            }
            double qtyValue = Double.parseDouble(salesrec.getQuantitySold().trim());
            if (qtyValue <= 0) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "Quantity sold must be greater than zero.");
                f.addMessage(null, message);
                return redirectUrl;
            }
            if (salesrec.getPriceperUnit() == null || salesrec.getPriceperUnit().trim().isEmpty()) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "Price per unit cannot be zero.");
                f.addMessage(null, message);
                return redirectUrl;
            }
            
            if (salesrec.getBuyerId() == null || salesrec.getPriceperUnit().trim().isEmpty()) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "A buyer must be selected.");
                f.addMessage(null, message);
                return redirectUrl;
            }
            
            invrec = new InventoryDTO();
            invrec.setCropId(salesrec.getCropId());
            invrec.setHarvestId(salesrec.getHarvestId());
            invrec.setProductId(salesrec.getProdId());
            farmondto.setInventoryrec(invrec);
            farmondto = clientService.callSumForHarCropProdService(farmondto);
            String qtyString = farmondto.getInventoryrec().getCurrentQty();
            BigDecimal qty = new BigDecimal(qtyString.trim());
            BigDecimal qtySold = new BigDecimal(salesrec.getQuantitySold().trim());
            BigDecimal oldQty = new BigDecimal(oldAmount.trim());
            BigDecimal totalOldQty = oldQty.add(qty);
            if (qtySold.compareTo(totalOldQty)>0) {
                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "Quantity sold cannot be more than the amount in the stock.");
                f.addMessage(null, message);
                return redirectUrl;
            }
            
//            CropDTO croprec = new CropDTO();
//            croprec.setCropId(salesrec.getCropId());
//            croprec.setHarvestid(salesrec.getHarvestId());
//            farmondto.setCroprec(croprec);
//            farmondto = clientService.callCropHarRecFirstService(farmondto);
//            croprec = farmondto.getCroprec();
//            String cropadddate = croprec.getStartDate();
//            Date cropsdate = sdf.parse(cropadddate);
//            if (sdf.parse(salesrec.getSalesDate()).before(cropsdate)) {
//                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
//                        "Sales date cannot be before the corresponding crop add date for this harvest.");
//                f.addMessage(null, message);
//                return redirectUrl;
//            }
            
//            InvDetails invdetailsrec = new InvDetails();
//            invdetailsrec.setCropId(salesrec.getCropId());
//            invdetailsrec.setHarvestId(salesrec.getHarvestId());
//            invdetailsrec.setProductId(salesrec.getProdId());
//            farmondto.setInvdetailsrec(invdetailsrec);
//            farmondto = clientService.callFirstInvForCropService(farmondto);
//            invdetailsrec = farmondto.getInvdetailsrec();
//            String firstinvdtstr = invdetailsrec.getLastupdatedate();
//            Date firstinvdt = sdf.parse(firstinvdtstr);
//            if (sdf.parse(salesrec.getSalesDate()).before(firstinvdt)) {
//                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
//                        "Sales date cannot be before the corresponding stock add date.");
//                f.addMessage(null, message);
//                return redirectUrl;
//            }

            InventoryDTO invstockrec = new InventoryDTO();
            invstockrec.setCropId(salesrec.getCropId());
            invstockrec.setHarvestId(salesrec.getHarvestId());
            invstockrec.setProductId(salesrec.getProdId());
            invstockrec.setLastupdatedate(salesrec.getSalesDate());
            farmondto.setInventoryrec(invstockrec);
            farmondto = clientService.callStockInvBefSaleProdService(farmondto);
            invstockrec = farmondto.getInventoryrec();
            BigDecimal stockInput = new BigDecimal(salesrec.getQuantitySold());
            BigDecimal stockBeforeSdt = new BigDecimal(invstockrec.getCurrentQty());
            BigDecimal oldQtyEdit = new BigDecimal(oldAmount.trim());
            BigDecimal totalOldQtyedit = oldQtyEdit.add(stockBeforeSdt);
            if (stockInput.compareTo(totalOldQtyedit) > 0) {

                message = new FacesMessage(FacesMessage.SEVERITY_ERROR, "Failure",
                        "Quantity sold cannot be more than the current inventory "
                        + "as of given sales date "+salesrec.getSalesDate()+". It should be < "+ 
                                totalOldQtyedit.toPlainString());
                f.addMessage(null, message);
                return redirectUrl;
            }
            
            invrec.setLastupdatedate(salesrec.getSalesDate());
            farmondto.setInventoryrec(invrec);
            farmondto = clientService.callLastInvForSalesService(farmondto);
            invrec = farmondto.getInventoryrec();
            float invcurrqty = Float.parseFloat(salesrec.getQuantitySold()) * (-1);
            invrec.setCurrentQty(String.format("%.2f", invcurrqty));
//            invrec.setLastupdatedate(salesrec.getSalesDate());
            farmondto.setInventoryrec(invrec);
            farmondto = clientService.callEditInvService(farmondto);
            inveditres = farmondto.getResponses().getFarmon_EDIT_RES();
            if (inveditres == SUCCESS) {
                farmondto.setSalesrec(salesrec);
                farmondto = clientService.callEditSalesRecService(farmondto);
                saleseditres = farmondto.getResponses().getFarmon_EDIT_RES();
                if (saleseditres == SUCCESS) {
                    cropprodrec = new CropProductDTO();
                    cropprodrec.setCropId(salesrec.getCropId());
                    cropprodrec.setProductId(salesrec.getProdId());
                    farmondto.setCropprodrec(cropprodrec);
                    farmondto = clientService.callCropprodForCropProdService(farmondto);
                    cropprodrec = farmondto.getCropprodrec();
                    float quantity = Float.parseFloat(cropprodrec.getTotalstock());
                    quantity = quantity + Float.parseFloat(oldAmount) - Float.parseFloat(salesrec.getQuantitySold());
                    cropprodrec.setTotalstock(String.format("%.2f", quantity));
                    farmondto.setCropprodrec(cropprodrec);
                    farmondto = clientService.callEditCropProdService(farmondto);
                    cropprodres = farmondto.getResponses().getFarmon_EDIT_RES();
                    if (cropprodres == SUCCESS) {
                        exprec = new ExpenseDTO();
                        exprec.setExpenseRefId(salesrec.getSalesId());
                        exprec.setExpenseType("SALE");
                        farmondto.setExpenserec(exprec);
                        farmondto = clientService.callGetExpRecService(farmondto);
                        exprec = farmondto.getExpenserec();
                        float rate = Float.parseFloat("-" + salesrec.getPriceperUnit());
                        float appliedQuantity = Float.parseFloat(salesrec.getQuantitySold());
                        float totalSalesAmt = rate * appliedQuantity;
                        exprec.setExpenditure(String.format("%.2f", totalSalesAmt));
                        exprec.setDate(salesrec.getSalesDate());
                        farmondto.setExpenserec(exprec);
                        farmondto = clientService.callEditExpService(farmondto);
                        expeditres = farmondto.getResponses().getFarmon_EDIT_RES();
                        if (expeditres == SUCCESS) {
                            reccount = reccount + 1;
                        } else {
                            break;
                        }
                    }
                }
            }
        }
        if (reccount == salesrecords.size()) {
            message = new FacesMessage(FacesMessage.SEVERITY_INFO, "Success",
                    "Last Sale is updated in inventory successfully.");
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

    public List<SalesDTO> getSalesrecords() {
        return salesrecords;
    }

    public void setSalesrecords(List<SalesDTO> salesrecords) {
        this.salesrecords = salesrecords;
    }

    public List<String> getExistingAmounts() {
        return existingAmounts;
    }

    public void setExistingAmounts(List<String> existingAmounts) {
        this.existingAmounts = existingAmounts;
    }

//    public List<String> getExistPriceperUnit() {
//        return existPriceperUnit;
//    }
//
//    public void setExistPriceperUnit(List<String> existPriceperUnit) {
//        this.existPriceperUnit = existPriceperUnit;
//    }

    public List<BuyerDTO> getBuyerlist() {
        return buyerlist;
    }

    public void setBuyerlist(List<BuyerDTO> buyerlist) {
        this.buyerlist = buyerlist;
    }

//    public List<String> getExistUpdDate() {
//        return existUpdDate;
//    }
//
//    public void setExistUpdDate(List<String> existUpdDate) {
//        this.existUpdDate = existUpdDate;
//    }
    
}
