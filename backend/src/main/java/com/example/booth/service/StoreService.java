package com.example.booth.service;

import com.example.booth.entity.Store;

import java.util.List;

public interface StoreService {
    List<Store> getStoreTree();
    
    Store getStoreById(Long id);
    
    Store createStore(Store store);
    
    Store updateStore(Store store);
    
    void deleteStore(Long id);
    
    List<Store> getAllStores();
}
