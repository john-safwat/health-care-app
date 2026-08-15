-- V3__create_specialty_tables.sql
-- Create specialties table and seed standard medical specialties

CREATE TABLE IF NOT EXISTS specialties (
    id UUID PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    name_en VARCHAR(100) NOT NULL,
    name_ar VARCHAR(100) NOT NULL,
    description_en TEXT,
    description_ar TEXT,
    icon_url VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE,
    updated_by VARCHAR(255),
    CONSTRAINT uk_specialties_code UNIQUE (code)
);

-- Seed standard medical specialties
INSERT INTO specialties (id, code, name_en, name_ar, description_en, description_ar, icon_url, is_active, created_at, created_by)
VALUES
    ('a0000000-0000-0000-0000-000000000001', 'CARDIOLOGY', 'Cardiology', 'أمراض القلب', 'Cardiovascular health and diseases', 'صحة وأمراض القلب والأوعية الدموية', 'https://icons.example.com/cardiology.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM'),
    ('a0000000-0000-0000-0000-000000000002', 'DERMATOLOGY', 'Dermatology', 'الأمراض الجلدية', 'Skin, hair, and nail health', 'صحة وعلاج الجلد والشعر والأظافر', 'https://icons.example.com/dermatology.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM'),
    ('a0000000-0000-0000-0000-000000000003', 'PEDIATRICS', 'Pediatrics', 'طب الأطفال', 'Medical care for infants, children, and adolescents', 'الرعاية الطبية للرضع والأطفال والمراهقين', 'https://icons.example.com/pediatrics.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM'),
    ('a0000000-0000-0000-0000-000000000004', 'ORTHOPEDICS', 'Orthopedics', 'طب العظام', 'Bones, joints, ligaments, and tendons', 'أمراض وجراحة العظام والمفاصل والأربطة', 'https://icons.example.com/orthopedics.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM'),
    ('a0000000-0000-0000-0000-000000000005', 'NEUROLOGY', 'Neurology', 'طب المخ والأعصاب', 'Brain and nervous system disorders', 'أمراض واضطرابات الجهاز العصبي والمخ', 'https://icons.example.com/neurology.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM'),
    ('a0000000-0000-0000-0000-000000000006', 'OPHTHALMOLOGY', 'Ophthalmology', 'طب وجراحة العيون', 'Eye and vision care', 'علاج وجراحة العيون والرؤية', 'https://icons.example.com/ophthalmology.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM'),
    ('a0000000-0000-0000-0000-000000000007', 'DENTISTRY', 'Dentistry', 'طب وجراحة الأسنان', 'Oral health and dental surgery', 'صحة الفم وجراحة وتجميل الأسنان', 'https://icons.example.com/dentistry.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM'),
    ('a0000000-0000-0000-0000-000000000008', 'GENERAL_PRACTICE', 'General Practice', 'طب عام', 'Primary care and family medicine', 'الرعاية الصحية الأولية وطب الأسرة', 'https://icons.example.com/general_practice.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM'),
    ('a0000000-0000-0000-0000-000000000009', 'PSYCHIATRY', 'Psychiatry', 'الطب النفسي', 'Mental health and behavioral disorders', 'الصحة النفسية وعلاج الاضطرابات السلوكية', 'https://icons.example.com/psychiatry.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM'),
    ('a0000000-0000-0000-0000-000000000010', 'GYNECOLOGY', 'Obstetrics & Gynecology', 'النساء والتوليد', 'Women health, pregnancy, and childbirth', 'صحة المرأة ورعاية الحمل والولادة', 'https://icons.example.com/gynecology.svg', TRUE, CURRENT_TIMESTAMP, 'SYSTEM');
