i = 0
s = 0
n = 10

top = 1_000_000
z = 0
u = 1
while (i < top) {
    i = i + u

    p = u
    j = z
    while (j < n) {
        p = p * i
        j = j + u
    }

    s = s + p
}

return s

