CREATE TABLE IF NOT EXISTS inquiry (

                                          GUID UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                          product_ref_id UUID NOT NULL,
                                          manager_ref_id UUID NOT NULL,
                                          customer_ref_id UUID NOT NULL,
                                          source VARCHAR(100) NOT NULL,
                                          status VARCHAR(50) NOT NULL,
                                          comment TEXT,
                                          note TEXT,
                                          created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                          updated_at TIMESTAMP

);