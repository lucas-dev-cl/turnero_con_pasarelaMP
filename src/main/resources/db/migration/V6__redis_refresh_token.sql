-- Hacer refresh_token nullable ya que ahora se guarda en Redis
ALTER TABLE comercio_mercado_pago ALTER COLUMN refresh_token DROP NOT NULL;