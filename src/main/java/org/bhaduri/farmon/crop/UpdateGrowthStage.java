/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSF/JSFManagedBean.java to edit this template
 */
package org.bhaduri.farmon.crop;

import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.CropDTO;
import org.farmon.farmondto.CropProductDTO;
import org.farmon.farmondto.FarmonDTO;
import org.farmon.farmondto.GrowthStageDTO;
import org.farmon.farmondto.HarvestDTO;
import org.farmon.farmondto.ProductStageDTO;

/**
 *
 * @author sb
 */
@Named(value = "updateGrowthStage")
@ViewScoped
public class UpdateGrowthStage implements Serializable {

    private String harvestId;
    private HarvestDTO harvestRecord;
    private String cropId;
    private String cropname;
    private String cropProdId;
    private String cropprodname;
    
    private List<GrowthStageDTO> growthStageLst;
    public UpdateGrowthStage() {
    }
    public void fillValues() {
        
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        
        growthStageLst = new ArrayList<>();
        farmondto = clientService.callGetGrwothLCIdService(farmondto);
        List<GrowthStageDTO> growthStgLCLst = farmondto.getGrowthstagelist();
        GrowthStageDTO lastGTrec = new GrowthStageDTO();
        for (int i = 0; i < growthStgLCLst.size(); i++) {
            lastGTrec.setLifeCycleId(growthStgLCLst.get(i).getLifeCycleId());
            farmondto.setGrowthstagerec(lastGTrec);
            farmondto = clientService.callGetLatestGrthStgLCService(farmondto);
            growthStageLst.add(farmondto.getGrowthstagerec());
        }
        
        harvestRecord = new HarvestDTO();
        harvestRecord.setHarvestid(harvestId);
        farmondto.setHarvestrecord(harvestRecord);
        farmondto = clientService.callHarvestRecService(farmondto);
        harvestRecord = farmondto.getHarvestrecord();
        
        CropDTO croprec = new CropDTO();
        croprec.setCropId(cropId);
        farmondto.setCroprec(croprec);
        farmondto = clientService.callCropRecService(farmondto);
        cropname = farmondto.getCroprec().getCropName();
        
        CropProductDTO cropprodrec = new CropProductDTO();
        cropprodrec.setCropId(cropId);
        cropprodrec.setProductId(cropProdId);
        farmondto.setCropprodrec(cropprodrec);
        farmondto = clientService.callCropprodForCropProdService(farmondto);
        cropprodname = farmondto.getCropprodrec().getProductName();
        
        ProductStageDTO stagerec = new ProductStageDTO();
        stagerec.setCropId(cropId);
        stagerec.setProductId(cropProdId);
        stagerec.setProdStageId("1");
        farmondto.setProdstagerec(stagerec);
        farmondto = clientService.callStageForCropProdStgidService(farmondto);
//        firststage = farmondto.getProdstagerec();
    }
}
