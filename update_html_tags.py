import os, glob, re

target_dir = r'd:\Java_Watch\demo\src\main\resources\templates\user'
files = glob.glob(os.path.join(target_dir, '*.html'))

for f in files:
    if os.path.basename(f) == 'Home.html': continue
    with open(f, 'r', encoding='utf-8') as file:
        content = file.read()
    
    modified = False
    
    # Update <html> tag
    if '<html ' in content and 'xmlns:th' not in content:
        content = re.sub(r'<html\s+class="dark"\s+lang="[^"]*"\s*>', '<html class="dark" lang="vi" xmlns:th="http://www.thymeleaf.org" xmlns:sec="http://www.thymeleaf.org/extras/spring-security">', content)
        modified = True
        
    if modified:
        with open(f, 'w', encoding='utf-8') as file:
            file.write(content)
        print(f'Updated {os.path.basename(f)}')
