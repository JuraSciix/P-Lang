# const_1 $0
a = 1
# const_2 $1
b = 2

# mov $0 $2
# mul $2 $1
c = a * b

# mov $0 $2
# mov $1 $0
# mul $0 $2
a = b * a

# mul $0 $1
a = a * b